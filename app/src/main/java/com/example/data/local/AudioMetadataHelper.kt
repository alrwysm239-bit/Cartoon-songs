package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.BulkMp3Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object AudioMetadataHelper {
    const val MAX_UPLOAD_BYTES = 50L * 1024L * 1024L // 50 MB matches Supabase bucket limit

    suspend fun extractBulkItem(context: Context, uri: Uri): BulkMp3Item = withContext(Dispatchers.IO) {
        var displayName = "audio.mp3"
        var sizeBytes = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0) {
                    sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }

        val mimeType = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "audio/mpeg"
        var id3Title: String? = null
        var durationSeconds = 135

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            id3Title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            if (durationMs != null && durationMs > 0L) {
                durationSeconds = (durationMs / 1000L).toInt().coerceAtLeast(1)
            }
        } catch (_: Throwable) {
            // Fall back cleanly to filename if metadata tags are absent/unreadable
        } finally {
            runCatching { retriever.release() }
        }

        val cleanFallback = displayName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "نشيد صوتي" }

        BulkMp3Item(
            id = UUID.randomUUID().toString(),
            uriString = uri.toString(),
            originalFileName = displayName,
            title = id3Title ?: cleanFallback,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            durationSeconds = durationSeconds,
        )
    }

    suspend fun readAudioBytes(context: Context, uriString: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val stream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("تعذر فتح الملف الصوتي")
                stream.use { input ->
                    val bytes = input.readBytes()
                    if (bytes.isEmpty()) {
                        throw IllegalArgumentException("الملف الصوتي فارغ")
                    }
                    if (bytes.size.toLong() > MAX_UPLOAD_BYTES) {
                        throw IllegalArgumentException("حجم الملف يتجاوز 50 ميجابايت")
                    }
                    bytes
                }
            }
        }

    const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L

    suspend fun readImageFile(
        context: Context,
        uriString: String,
    ): Result<Triple<String, ByteArray, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val cr = context.contentResolver
            var displayName = "cover_${System.currentTimeMillis()}.jpg"
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
            }
            val mimeType = cr.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
            val stream = cr.openInputStream(uri)
                ?: throw IllegalStateException("تعذر فتح صورة الغلاف")
            val bytes = stream.use { it.readBytes() }
            if (bytes.isEmpty()) {
                throw IllegalArgumentException("صورة الغلاف فارغة")
            }
            if (bytes.size.toLong() > MAX_IMAGE_BYTES) {
                throw IllegalArgumentException("حجم صورة الغلاف يتجاوز 10 ميجابايت")
            }
            Triple(displayName, bytes, mimeType)
        }
    }
}
