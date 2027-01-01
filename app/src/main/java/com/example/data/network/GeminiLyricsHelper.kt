package com.example.data.network

import android.util.Base64
import com.example.data.model.LyricLine
import com.example.data.model.SyncedLyricsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ExtractedLyricsResult(
    val rawLrcText: String,
    val lines: List<LyricLine>,
)

/**
 * Calls the Gemini REST API directly using the admin's own API key stored locally
 * (encrypted via AndroidKeyStore). No API key is ever hardcoded in the app.
 */
object GeminiLyricsHelper {
    private const val MODEL_ID = "gemini-2.5-flash"
    private const val GENERATE_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_ID:generateContent"
    private const val UPLOAD_URL =
        "https://generativelanguage.googleapis.com/upload/v1beta/files"
    private const val INLINE_MAX_BYTES = 18 * 1024 * 1024 // 18 MB safe inline threshold
    private const val MAX_AUDIO_BYTES = 48 * 1024 * 1024

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private const val TRANSCRIPTION_PROMPT =
        "استمع لهذا الملف الصوتي (نشيد أطفال بدون موسيقى) واستخرج كلماته بدقة سطراً بسطر مع توقيت كل سطر.\n" +
            "المتطلبات الصارمة:\n" +
            "1) أخرج الكلمات فقط بصيغة LRC بهذا الشكل الدقيق:\n" +
            "[00:05] سطر النشيد الأول\n" +
            "[00:11] سطر النشيد الثاني\n" +
            "2) استخدم الأرقام الإنجليزية داخل الأقواس [mm:ss].\n" +
            "3) لا تضف أي مقدمة أو شرح أو تعليق خارج أسطر الكلمات.\n" +
            "4) إذا كان النشيد بالإنجليزية أو لغة أخرى فاكتبه بلغته الأصلية."

    suspend fun extractLyricsFromAudio(
        apiKey: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        audioUrl: String?,
    ): Result<ExtractedLyricsResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال مفتاح Gemini API أولاً"),
            )
        }

        val resolvedBytes: ByteArray
        val resolvedMime: String
        if (audioBytes != null && audioBytes.isNotEmpty()) {
            resolvedBytes = audioBytes
            resolvedMime = normalizeMimeType(audioMimeType, audioUrl)
        } else if (!audioUrl.isNullOrBlank()) {
            val dl = downloadAudioBytes(audioUrl)
            if (dl.isFailure) return@withContext Result.failure(dl.exceptionOrNull()!!)
            val (bytes, mime) = dl.getOrThrow()
            resolvedBytes = bytes
            resolvedMime = normalizeMimeType(audioMimeType ?: mime, audioUrl)
        } else {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى رفع الملف الصوتي أو إدخال رابطه أولاً"),
            )
        }

        if (resolvedBytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("الملف الصوتي فارغ"))
        }
        if (resolvedBytes.size > MAX_AUDIO_BYTES) {
            return@withContext Result.failure(
                IllegalArgumentException("حجم الملف الصوتي كبير جداً للاستخراج (الحد الأقصى 48 ميجابايت)"),
            )
        }

        runCatching {
            val audioPart = if (resolvedBytes.size <= INLINE_MAX_BYTES) {
                val base64Audio = Base64.encodeToString(resolvedBytes, Base64.NO_WRAP)
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", resolvedMime)
                        .put("data", base64Audio),
                )
            } else {
                val fileUri = uploadToGeminiFilesApi(cleanKey, resolvedBytes, resolvedMime)
                JSONObject().put(
                    "file_data",
                    JSONObject()
                        .put("mime_type", resolvedMime)
                        .put("file_uri", fileUri),
                )
            }

            val bodyJson = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", TRANSCRIPTION_PROMPT))
                            .put(audioPart),
                    ),
                ),
            ).put(
                "generationConfig",
                JSONObject().put("temperature", 0.2),
            )

            val request = Request.Builder()
                .url(GENERATE_URL)
                .header("x-goog-api-key", cleanKey)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiErr = runCatching {
                        JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                    }.getOrDefault("")
                    val msg = when (response.code) {
                        400 -> if (apiErr.contains("API key", ignoreCase = true)) {
                            "مفتاح Gemini API غير صالح"
                        } else {
                            "تعذر معالجة الملف الصوتي (${apiErr.ifBlank { "400" }})"
                        }
                        401, 403 -> "مفتاح Gemini API مرفوض أو لا يملك الصلاحية"
                        429 -> "تم تجاوز حد الطلبات لمفتاح Gemini مؤقتاً"
                        else -> "خطأ من Gemini API (${response.code})${if (apiErr.isNotBlank()) ": $apiErr" else ""}"
                    }
                    throw IllegalStateException(msg)
                }

                val text = extractCandidateText(raw)
                    .replace("```lrc", "", ignoreCase = true)
                    .replace("```", "")
                    .trim()
                if (text.isBlank()) {
                    throw IllegalStateException("لم يُرجع Gemini أي كلمات لهذا الملف")
                }
                val parsedLines = SyncedLyricsHelper.parseFromText(text)
                val normalizedText = SyncedLyricsHelper.serializeToLyricsText(parsedLines).ifBlank { text }
                ExtractedLyricsResult(
                    rawLrcText = normalizedText,
                    lines = parsedLines,
                )
            }
        }
    }

    private fun downloadAudioBytes(url: String): Result<Pair<ByteArray, String?>> = runCatching {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) && !trimmed.startsWith("http://", ignoreCase = true)) {
            throw IllegalArgumentException("رابط الملف الصوتي غير صالح")
        }
        val req = Request.Builder().url(trimmed).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذر تنزيل الملف الصوتي من الرابط (${resp.code})")
            }
            val bytes = resp.body?.bytes() ?: throw IllegalStateException("الملف الصوتي فارغ")
            bytes to resp.header("Content-Type")
        }
    }

    private fun uploadToGeminiFilesApi(
        apiKey: String,
        bytes: ByteArray,
        mimeType: String,
    ): String {
        val initBody = JSONObject().put(
            "file",
            JSONObject().put("display_name", "nasheed_audio_${System.currentTimeMillis()}"),
        )
        val startReq = Request.Builder()
            .url(UPLOAD_URL)
            .header("x-goog-api-key", apiKey)
            .header("X-Goog-Upload-Protocol", "resumable")
            .header("X-Goog-Upload-Command", "start")
            .header("X-Goog-Upload-Header-Content-Length", bytes.size.toString())
            .header("X-Goog-Upload-Header-Content-Type", mimeType)
            .header("Content-Type", "application/json")
            .post(initBody.toString().toRequestBody(jsonMediaType))
            .build()

        val uploadUrl = client.newCall(startReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذر بدء رفع الملف الصوتي إلى Gemini (${resp.code})")
            }
            resp.header("X-Goog-Upload-URL")
                ?: throw IllegalStateException("لم يرجع Gemini رابط الرفع المؤقت")
        }

        val uploadReq = Request.Builder()
            .url(uploadUrl)
            .header("Content-Length", bytes.size.toString())
            .header("X-Goog-Upload-Offset", "0")
            .header("X-Goog-Upload-Command", "upload, finalize")
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()

        return client.newCall(uploadReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("فشل رفع الملف الصوتي إلى Gemini (${resp.code})")
            }
            val fileObj = JSONObject(raw).optJSONObject("file")
            fileObj?.optString("uri").takeIf { !it.isNullOrBlank() }
                ?: throw IllegalStateException("تعذر قراءة معرّف الملف من Gemini")
        }
    }

    private fun extractCandidateText(rawJson: String): String {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        return buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (partText.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(partText)
                }
            }
        }
    }

    private fun normalizeMimeType(mimeType: String?, url: String?): String {
        val clean = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (clean.startsWith("audio/")) return clean
        val ext = url?.substringBefore('?')?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return when (ext) {
            "m4a", "mp4", "aac" -> "audio/mp4"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "flac" -> "audio/flac"
            "webm" -> "audio/webm"
            else -> "audio/mpeg"
        }
    }
}
