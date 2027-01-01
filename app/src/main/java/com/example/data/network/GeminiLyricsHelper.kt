package com.example.data.network

import android.util.Base64
import com.example.data.model.LyricLine
import com.example.data.model.LyricsLanguage
import com.example.data.model.SyncedLyricsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ExtractedLyricsResult(
    val rawLrcText: String,
    val lines: List<LyricLine>,
    val modelUsed: String = GeminiLyricsHelper.DEFAULT_MODEL_ID,
)

/**
 * Calls the Gemini REST API directly using the admin's own API key stored locally
 * (encrypted via AndroidKeyStore). No API key is ever hardcoded in the app.
 *
 * - Default model: gemini-3.5-flash-lite (editable from Admin panel).
 * - MP3 / audio files up to 14 MB raw (~18.6 MB Base64) are sent inline via `inline_data`.
 * - Larger audio files (including > 20 MB up to 50 MB) are uploaded via the resumable
 *   Gemini Files API (`upload/v1beta/files`), polled until ACTIVE, and sent via `file_data`.
 */
object GeminiLyricsHelper {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"

    private const val BASE_API_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val UPLOAD_URL = "https://generativelanguage.googleapis.com/upload/v1beta/files"
    // Base64 expands raw bytes by ~33%; 14 MB raw stays safely under the 20 MB total request limit.
    private const val INLINE_MAX_BYTES = 14 * 1024 * 1024
    private const val MAX_AUDIO_BYTES = 50 * 1024 * 1024 // Matches Supabase Storage bucket limit
    private const val FILE_POLL_INTERVAL_MS = 1500L
    private const val FILE_POLL_MAX_ATTEMPTS = 24

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private fun buildTranscriptionPrompt(language: LyricsLanguage): String {
        val languageInstruction = when (language) {
            LyricsLanguage.BOTH ->
                "النشيد ثنائي اللغة (عربي وإنجليزي): اكتب كل مقطع عربي بالحروف العربية فقط، وكل مقطع إنجليزي بالحروف الإنجليزية فقط، تماماً كما يُنشد."
            LyricsLanguage.ARABIC ->
                "لغة النشيد: العربية. اكتب كل ما يُنشد بالحروف العربية فقط دون ترجمة أو كتابة بحروف لاتينية."
            LyricsLanguage.ENGLISH ->
                "لغة النشيد: الإنجليزية. اكتب كل ما يُنشد بالحروف الإنجليزية فقط (وإن وُجدت كلمات أو عبارات عربية تُنشد بالعربية فاكتبها بالحروف العربية الأصلية دون ترجمة)."
        }

        return "استمع لهذا الملف الصوتي (نشيد أطفال بدون موسيقى) من البداية إلى النهاية واكتب كل ما يُنشد حرفياً بدقة.\n" +
            "$languageInstruction\n" +
            "القواعد الصارمة:\n" +
            "1) اكتب كل سطر بلغته وخطه الأصلي: العربي بالحروف العربية والإنجليزي بالحروف الإنجليزية.\n" +
            "2) ممنوع الترجمة أو إعادة الصياغة أو كتابة العربي بحروف لاتينية (Franco/Arabizi) أو كتابة الإنجليزي بحروف عربية.\n" +
            "3) ممنوع حذف أو اختصار أي مقطع أو كلمة أو تكرار؛ اكتب جميع التكرارات والجمل كما تُنشد وبنفس ترتيب الإنشاد الفعلي.\n" +
            "4) أضف توقيت بداية كل سطر بصيغة [mm:ss] بأرقام إنجليزية، مثل:\n" +
            "[00:05] سطر النشيد الأول\n" +
            "[00:12] First English lyric line\n" +
            "5) أخرج أسطر الكلمات الموقّتة فقط دون أي مقدمة أو شرح أو تعليق أو علامات Markdown."
    }

    fun normalizeModelId(raw: String?): String {
        val cleaned = raw
            ?.trim()
            ?.removePrefix("models/")
            ?.trim()
            .orEmpty()
        return cleaned.ifBlank { DEFAULT_MODEL_ID }
    }

    suspend fun extractLyricsFromAudio(
        apiKey: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        audioUrl: String?,
        modelId: String = DEFAULT_MODEL_ID,
        language: LyricsLanguage = LyricsLanguage.BOTH,
    ): Result<ExtractedLyricsResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال مفتاح Gemini API أولاً"),
            )
        }
        val resolvedModel = normalizeModelId(modelId)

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
                IllegalArgumentException("حجم الملف الصوتي كبير جداً للاستخراج (الحد الأقصى 50 ميجابايت)"),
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
                            .put(audioPart)
                            .put(JSONObject().put("text", buildTranscriptionPrompt(language))),
                    ),
                ),
            ).put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.1)
                    .put("maxOutputTokens", 8192),
            )

            val encodedModel = URLEncoder.encode(resolvedModel, "UTF-8")
            val generateUrl = "$BASE_API_URL/models/$encodedModel:generateContent"
            val request = Request.Builder()
                .url(generateUrl)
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
                        404 -> "الموديل ($resolvedModel) غير متاح (404). يمكنك تعديل اسم الموديل من لوحة التحكم." +
                            if (apiErr.isNotBlank()) " — $apiErr" else ""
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
                    modelUsed = resolvedModel,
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

    private suspend fun uploadToGeminiFilesApi(
        apiKey: String,
        bytes: ByteArray,
        mimeType: String,
    ): String {
        val initBody = JSONObject().put(
            "file",
            JSONObject()
                .put("display_name", "nasheed_audio_${System.currentTimeMillis()}")
                .put("mime_type", mimeType),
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
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val apiErr = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IllegalStateException(
                    "تعذر بدء رفع الملف الصوتي إلى Gemini Files API (${resp.code})${if (apiErr.isNotBlank()) ": $apiErr" else ""}",
                )
            }
            resp.header("X-Goog-Upload-URL")
                ?: throw IllegalStateException("لم يرجع Gemini رابط الرفع المؤقت")
        }

        val uploadReq = Request.Builder()
            .url(uploadUrl)
            .header("x-goog-api-key", apiKey)
            .header("Content-Length", bytes.size.toString())
            .header("X-Goog-Upload-Offset", "0")
            .header("X-Goog-Upload-Command", "upload, finalize")
            .header("Content-Type", mimeType)
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()

        val (fileUri, fileName, initialState) = client.newCall(uploadReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val apiErr = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IllegalStateException(
                    "فشل رفع الملف الصوتي إلى Gemini Files API (${resp.code})${if (apiErr.isNotBlank()) ": $apiErr" else ""}",
                )
            }
            val fileObj = JSONObject(raw).optJSONObject("file")
            val uri = fileObj?.optString("uri").takeIf { !it.isNullOrBlank() }
                ?: throw IllegalStateException("تعذر قراءة رابط الملف من Gemini Files API")
            val name = fileObj?.optString("name").orEmpty()
            val state = fileObj?.optString("state").orEmpty()
            Triple(uri, name, state)
        }

        if (initialState.equals("PROCESSING", ignoreCase = true) && fileName.isNotBlank()) {
            waitForFileActive(apiKey, fileName)
        } else if (initialState.equals("FAILED", ignoreCase = true)) {
            throw IllegalStateException("فشل Gemini في معالجة الملف الصوتي المرفوع")
        }

        return fileUri
    }

    private suspend fun waitForFileActive(apiKey: String, fileName: String) {
        val normalizedPath = fileName.trimStart('/')
        repeat(FILE_POLL_MAX_ATTEMPTS) {
            delay(FILE_POLL_INTERVAL_MS)
            val statusReq = Request.Builder()
                .url("$BASE_API_URL/$normalizedPath")
                .header("x-goog-api-key", apiKey)
                .get()
                .build()
            val state = client.newCall(statusReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val raw = resp.body?.string().orEmpty()
                runCatching { JSONObject(raw).optString("state").orEmpty() }.getOrDefault("")
            }
            if (state.equals("ACTIVE", ignoreCase = true)) return
            if (state.equals("FAILED", ignoreCase = true)) {
                throw IllegalStateException("فشل Gemini في معالجة الملف الصوتي الكبير")
            }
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
        return when (clean) {
            "audio/mpeg", "audio/mp3", "audio/x-mp3", "audio/mpg" -> "audio/mpeg"
            "audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac" -> "audio/mp4"
            "audio/wav", "audio/x-wav", "audio/wave" -> "audio/wav"
            "audio/ogg", "audio/opus" -> "audio/ogg"
            "audio/flac", "audio/x-flac" -> "audio/flac"
            "audio/webm" -> "audio/webm"
            else -> {
                if (clean.startsWith("audio/")) {
                    clean
                } else {
                    val ext = url?.substringBefore('?')?.substringAfterLast('.', "")?.lowercase().orEmpty()
                    when (ext) {
                        "m4a", "mp4", "aac" -> "audio/mp4"
                        "wav" -> "audio/wav"
                        "ogg", "opus" -> "audio/ogg"
                        "flac" -> "audio/flac"
                        "webm" -> "audio/webm"
                        else -> "audio/mpeg"
                    }
                }
            }
        }
    }
}
