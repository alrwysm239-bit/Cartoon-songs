package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.Song
import com.example.data.model.SongMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

class AudioDownloadManager(context: Context) {
    private val audioDir = File(context.filesDir, "downloaded_audio").apply {
        if (!exists()) mkdirs()
    }
    private val coversDir = File(audioDir, "covers").apply {
        if (!exists()) mkdirs()
    }
    private val metaDir = File(audioDir, "meta").apply {
        if (!exists()) mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloadedSongIds = MutableStateFlow(scanDownloadedIds())
    val downloadedSongIds: StateFlow<Set<String>> = _downloadedSongIds.asStateFlow()

    private val _downloadedCoverPaths = MutableStateFlow(scanDownloadedCovers())
    val downloadedCoverPaths: StateFlow<Map<String, String>> = _downloadedCoverPaths.asStateFlow()

    private val _totalStorageBytes = MutableStateFlow(calculateTotalStorageBytes())
    val totalStorageBytes: StateFlow<Long> = _totalStorageBytes.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private fun safeId(songId: String): String =
        songId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    fun getDownloadedFile(songId: String): File? {
        if (songId.isBlank()) return null
        val prefix = "${safeId(songId)}."
        return audioDir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith(prefix) && !it.name.endsWith(".part") && it.length() > 0L }
    }

    fun getDownloadedCoverFile(songId: String): File? {
        if (songId.isBlank()) return null
        val prefix = "${safeId(songId)}."
        return coversDir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith(prefix) && !it.name.endsWith(".part") && it.length() > 0L }
    }

    fun getPlayableUri(songId: String, remoteUrl: String?): Uri? {
        val local = getDownloadedFile(songId)
        if (local != null) {
            return Uri.fromFile(local)
        }
        val cleanRemote = remoteUrl?.trim().orEmpty()
        return if (cleanRemote.startsWith("http://") || cleanRemote.startsWith("https://")) {
            Uri.parse(cleanRemote)
        } else {
            null
        }
    }

    fun getPlayableCoverUri(songId: String, remoteUrl: String?): Uri? {
        val localCover = getDownloadedCoverFile(songId)
        if (localCover != null) {
            return Uri.fromFile(localCover)
        }
        val cleanRemote = remoteUrl?.trim().orEmpty()
        return if (cleanRemote.startsWith("http://") || cleanRemote.startsWith("https://")) {
            Uri.parse(cleanRemote)
        } else {
            null
        }
    }

    suspend fun downloadAudio(
        songId: String,
        remoteUrl: String,
        song: Song? = null,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (song != null && !song.isAudioFile) {
            return@withContext Result.failure(
                IllegalArgumentException("التنزيل متاح للملفات الصوتية المرفوعة فقط"),
            )
        }
        if (songId.isBlank() || remoteUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("رابط الملف الصوتي غير صالح"))
        }
        val safe = safeId(songId)
        _downloadProgress.update { it + (songId to 0f) }

        val ext = guessExtension(remoteUrl, fallback = "mp3")
        val tempFile = File(audioDir, "$safe.$ext.part")
        val targetFile = File(audioDir, "$safe.$ext")

        val result = runCatching {
            val request = Request.Builder().url(remoteUrl.trim()).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("فشل تنزيل الملف الصوتي (${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("استجابة فارغة من الخادم")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            copied += read
                            val pct = if (total > 0L) {
                                (copied.toFloat() / total.toFloat()).coerceIn(0.05f, 0.92f)
                            } else {
                                0.5f
                            }
                            _downloadProgress.update { it + (songId to pct) }
                        }
                        output.flush()
                    }
                }
            }
            audioDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("$safe.") && it.name != tempFile.name }
                ?.forEach { it.delete() }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            // Save cover image & lyrics metadata locally for complete offline playback
            if (song != null) {
                val coverUrl = song.effectiveThumbnailUrl
                if (coverUrl.startsWith("http://") || coverUrl.startsWith("https://")) {
                    downloadCoverQuietly(safe, coverUrl)
                }
                saveMetadataQuietly(safe, song)
            }
            _downloadProgress.update { it + (songId to 1f) }
            targetFile
        }

        _downloadProgress.update { it - songId }
        if (result.isFailure) {
            tempFile.delete()
        }
        refreshSnapshots()
        result
    }

    private fun downloadCoverQuietly(safeSongId: String, coverUrl: String) {
        runCatching {
            val ext = guessExtension(coverUrl, fallback = "jpg").let {
                if (it in setOf("jpg", "jpeg", "png", "webp")) it else "jpg"
            }
            val tempCover = File(coversDir, "$safeSongId.$ext.part")
            val targetCover = File(coversDir, "$safeSongId.$ext")
            val req = Request.Builder().url(coverUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                val body = resp.body ?: return
                body.byteStream().use { input ->
                    FileOutputStream(tempCover).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            }
            coversDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("$safeSongId.") && it.name != tempCover.name }
                ?.forEach { it.delete() }
            if (!tempCover.renameTo(targetCover)) {
                tempCover.copyTo(targetCover, overwrite = true)
                tempCover.delete()
            }
        }
    }

    private fun saveMetadataQuietly(safeSongId: String, song: Song) {
        runCatching {
            val obj = JSONObject().apply {
                put("id", song.id)
                put("category_id", song.categoryId ?: JSONObject.NULL)
                put("title", song.title)
                put("thumbnail_url", song.thumbnailUrl ?: JSONObject.NULL)
                put("source_permission", song.sourcePermission ?: JSONObject.NULL)
                put("duration", song.localDurationSeconds)
                put("audio_url", song.audioUrl ?: JSONObject.NULL)
                put("lyrics", song.lyrics ?: JSONObject.NULL)
                put("synced_lyrics", song.syncedLyrics ?: JSONObject.NULL)
                put("created_at", song.createdAt ?: JSONObject.NULL)
                put("no_music", song.noMusic)
                put("published", song.published)
            }
            File(metaDir, "$safeSongId.json").writeText(obj.toString(), Charsets.UTF_8)
        }
    }

    suspend fun getOfflineSongs(): List<Song> = withContext(Dispatchers.IO) {
        val ids = scanDownloadedIds()
        metaDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.mapNotNull { file ->
                runCatching {
                    val obj = JSONObject(file.readText(Charsets.UTF_8))
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    if (safeId(id) !in ids) return@mapNotNull null
                    val localCover = getDownloadedCoverFile(id)?.let { Uri.fromFile(it).toString() }
                    Song(
                        id = id,
                        categoryId = obj.optString("category_id").takeIf { it.isNotBlank() && it != "null" },
                        title = obj.optString("title", "نشيد صوتي"),
                        youtubeId = "",
                        thumbnailUrl = localCover ?: obj.optString("thumbnail_url").takeIf { it.isNotBlank() && it != "null" },
                        sourcePermission = obj.optString("source_permission").takeIf { it.isNotBlank() && it != "null" },
                        noMusic = obj.optBoolean("no_music", true),
                        published = obj.optBoolean("published", true),
                        localDurationSeconds = obj.optInt("duration", 135).coerceAtLeast(1),
                        createdAt = obj.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
                        mediaType = SongMediaType.AUDIO,
                        source = "audio",
                        audioUrl = obj.optString("audio_url").takeIf { it.isNotBlank() && it != "null" },
                        lyrics = obj.optString("lyrics").takeIf { it.isNotBlank() && it != "null" },
                        syncedLyrics = obj.optString("synced_lyrics").takeIf { it.isNotBlank() && it != "null" },
                    )
                }.getOrNull()
            }
            .orEmpty()
    }

    suspend fun deleteDownload(songId: String) = withContext(Dispatchers.IO) {
        val prefix = "${safeId(songId)}."
        audioDir.listFiles()?.filter { it.isFile && it.name.startsWith(prefix) }?.forEach { it.delete() }
        coversDir.listFiles()?.filter { it.isFile && it.name.startsWith(prefix) }?.forEach { it.delete() }
        File(metaDir, "${safeId(songId)}.json").takeIf { it.exists() }?.delete()
        refreshSnapshots()
    }

    suspend fun deleteAllDownloads() = withContext(Dispatchers.IO) {
        audioDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        coversDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        metaDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        refreshSnapshots()
    }

    private fun refreshSnapshots() {
        _downloadedSongIds.value = scanDownloadedIds()
        _downloadedCoverPaths.value = scanDownloadedCovers()
        _totalStorageBytes.value = calculateTotalStorageBytes()
    }

    private fun scanDownloadedIds(): Set<String> {
        return audioDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") && it.length() > 0L }
            ?.mapNotNull { file ->
                val dotIdx = file.name.lastIndexOf('.')
                if (dotIdx > 0) file.name.substring(0, dotIdx) else null
            }
            ?.toSet()
            ?: emptySet()
    }

    private fun scanDownloadedCovers(): Map<String, String> {
        return coversDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") && it.length() > 0L }
            ?.mapNotNull { file ->
                val dotIdx = file.name.lastIndexOf('.')
                if (dotIdx > 0) file.name.substring(0, dotIdx) to Uri.fromFile(file).toString() else null
            }
            ?.toMap()
            ?: emptyMap()
    }

    private fun calculateTotalStorageBytes(): Long {
        fun dirSize(dir: File): Long =
            dir.listFiles()?.sumOf { f -> if (f.isFile) f.length() else 0L } ?: 0L
        return dirSize(audioDir) + dirSize(coversDir) + dirSize(metaDir)
    }

    private fun guessExtension(url: String, fallback: String): String {
        val clean = url.substringBefore('?').substringAfterLast('.', "").lowercase()
        return when (clean) {
            "mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "jpg", "jpeg", "png", "webp" -> clean
            else -> fallback
        }
    }

    companion object {
        fun formatStorageSize(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val kb = bytes.toDouble() / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
            return String.format(Locale.US, "%.2f GB", mb / 1024.0)
        }
    }
}
