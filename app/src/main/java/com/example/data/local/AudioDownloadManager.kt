package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class AudioDownloadManager(context: Context) {
    private val audioDir = File(context.filesDir, "downloaded_audio").apply {
        if (!exists()) mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloadedSongIds = MutableStateFlow(scanDownloadedIds())
    val downloadedSongIds: StateFlow<Set<String>> = _downloadedSongIds.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private fun safeId(songId: String): String =
        songId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    fun getDownloadedFile(songId: String): File? {
        if (songId.isBlank()) return null
        val prefix = "${safeId(songId)}."
        return audioDir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith(prefix) && it.length() > 0L }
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

    suspend fun downloadAudio(songId: String, remoteUrl: String): Result<File> =
        withContext(Dispatchers.IO) {
            if (songId.isBlank() || remoteUrl.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("رابط الملف الصوتي غير صالح"))
            }
            _downloadProgress.update { it + (songId to 0f) }

            val ext = guessExtension(remoteUrl)
            val tempFile = File(audioDir, "${safeId(songId)}.$ext.part")
            val targetFile = File(audioDir, "${safeId(songId)}.$ext")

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
                                    (copied.toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f)
                                } else {
                                    0.5f
                                }
                                _downloadProgress.update { it + (songId to pct) }
                            }
                            output.flush()
                        }
                    }
                }
                // Remove older extensions if any
                audioDir.listFiles()
                    ?.filter { it.name.startsWith("${safeId(songId)}.") && it.name != tempFile.name }
                    ?.forEach { it.delete() }

                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                targetFile
            }

            _downloadProgress.update { it - songId }
            if (result.isFailure) {
                tempFile.delete()
            }
            _downloadedSongIds.value = scanDownloadedIds()
            result
        }

    suspend fun deleteDownload(songId: String) = withContext(Dispatchers.IO) {
        val prefix = "${safeId(songId)}."
        audioDir.listFiles()
            ?.filter { it.name.startsWith(prefix) }
            ?.forEach { it.delete() }
        _downloadedSongIds.value = scanDownloadedIds()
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

    private fun guessExtension(url: String): String {
        val clean = url.substringBefore('?').substringAfterLast('.', "").lowercase()
        return when (clean) {
            "mp3", "m4a", "aac", "ogg", "opus", "wav", "flac" -> clean
            else -> "mp3"
        }
    }
}
