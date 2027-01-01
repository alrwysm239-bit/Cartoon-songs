package com.example.data.network

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class GeneratedCoverResult(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String,
    val usedFallback: Boolean,
    val note: String? = null,
)

/**
 * Generates original kids-friendly nasheed cover art using the admin's own
 * device-stored Gemini API key (via AndroidKeyStore). If generation fails or
 * no key is saved, automatically creates a colorful local PNG cover with the
 * song title drawn on-device.
 */
object GeminiImageHelper {
    private val MODEL_CANDIDATES = listOf(
        "gemini-3.1-flash-lite-image",
        "gemini-3.1-flash-image",
        "gemini-2.5-flash-image",
    )

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private fun buildKidsCoverPrompt(songTitle: String): String =
        "Create a square 1:1 original children's storybook illustration suitable as a wholesome nasheed cover inspired by the theme: \"$songTitle\". " +
            "Use warm bright cheerful colors, soft clouds, stars, lantern glow, nature, and playful geometric shapes in a clean flat vector watercolor style. " +
            "STRICT RULES: completely original artwork only, NO famous characters, NO copyrighted mascots, NO brand logos, NO watermarks, NO musical instruments, and NO text or letters anywhere in the image."

    suspend fun generateCoverForTitle(
        apiKey: String,
        songTitle: String,
    ): GeneratedCoverResult = withContext(Dispatchers.IO) {
        val cleanTitle = songTitle.trim().ifBlank { "نشيد أطفال" }
        val cleanKey = apiKey.trim()

        if (cleanKey.isBlank()) {
            return@withContext GeneratedCoverResult(
                bytes = createColorfulFallbackCoverPng(cleanTitle),
                mimeType = "image/png",
                fileName = "cover_fallback_${System.currentTimeMillis()}.png",
                usedFallback = true,
                note = "لا يوجد مفتاح Gemini محفوظ — تم إنشاء غلاف ملون بالاسم داخل التطبيق",
            )
        }

        var lastError: String? = null
        for (modelId in MODEL_CANDIDATES) {
            val attempt = callGeminiImageModel(cleanKey, modelId, cleanTitle)
            if (attempt.isSuccess) {
                val (bytes, mime) = attempt.getOrThrow()
                val ext = when {
                    mime.contains("jpeg", ignoreCase = true) || mime.contains("jpg", ignoreCase = true) -> "jpg"
                    mime.contains("webp", ignoreCase = true) -> "webp"
                    else -> "png"
                }
                return@withContext GeneratedCoverResult(
                    bytes = bytes,
                    mimeType = mime,
                    fileName = "cover_ai_${System.currentTimeMillis()}.$ext",
                    usedFallback = false,
                    note = "تم إنشاء غلاف أصلي بالذكاء الاصطناعي بنجاح",
                )
            }
            lastError = attempt.exceptionOrNull()?.message
        }

        // Graceful fallback: generate a vibrant original cover with the title locally
        GeneratedCoverResult(
            bytes = createColorfulFallbackCoverPng(cleanTitle),
            mimeType = "image/png",
            fileName = "cover_fallback_${System.currentTimeMillis()}.png",
            usedFallback = true,
            note = "تعذر توليد الصورة عبر Gemini (${lastError ?: "غير متاح"}) — تم إنشاء غلاف ملون بالاسم",
        )
    }

    private fun callGeminiImageModel(
        apiKey: String,
        modelId: String,
        songTitle: String,
    ): Result<Pair<ByteArray, String>> = runCatching {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val bodyJson = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put("text", buildKidsCoverPrompt(songTitle)),
                    ),
                ),
            ),
        ).put(
            "generationConfig",
            JSONObject()
                .put(
                    "responseModalities",
                    JSONArray().put("IMAGE").put("TEXT"),
                )
                .put(
                    "imageConfig",
                    JSONObject().put("aspectRatio", "1:1"),
                ),
        )

        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IllegalStateException(msg.ifBlank { "HTTP ${response.code}" })
            }
            val root = JSONObject(raw)
            val candidates = root.optJSONArray("candidates")
                ?: throw IllegalStateException("لا توجد نتائج من النموذج")
            for (cIdx in 0 until candidates.length()) {
                val parts = candidates.optJSONObject(cIdx)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: continue
                for (pIdx in 0 until parts.length()) {
                    val part = parts.optJSONObject(pIdx) ?: continue
                    val inlineObj = part.optJSONObject("inlineData")
                        ?: part.optJSONObject("inline_data")
                        ?: continue
                    val b64 = inlineObj.optString("data").orEmpty()
                    if (b64.isNotBlank()) {
                        val mime = inlineObj.optString("mimeType")
                            .ifBlank { inlineObj.optString("mime_type", "image/png") }
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        if (bytes.isNotEmpty()) {
                            return@runCatching bytes to mime
                        }
                    }
                }
            }
            throw IllegalStateException("لم يرجع النموذج بيانات صورة")
        }
    }

    fun createColorfulFallbackCoverPng(songTitle: String, sizePx: Int = 768): ByteArray {
        val palettes = listOf(
            intArrayOf(Color.parseColor("#2A1B6E"), Color.parseColor("#6E44FF"), Color.parseColor("#3DD6D0")),
            intArrayOf(Color.parseColor("#0D3B3E"), Color.parseColor("#1D9A8C"), Color.parseColor("#FFC93C")),
            intArrayOf(Color.parseColor("#3E1A5E"), Color.parseColor("#C84B9E"), Color.parseColor("#FF9F68")),
            intArrayOf(Color.parseColor("#10316B"), Color.parseColor("#2A78D6"), Color.parseColor("#5FE3C2")),
            intArrayOf(Color.parseColor("#4A1942"), Color.parseColor("#893168"), Color.parseColor("#FFC857")),
        )
        val palette = palettes[abs(songTitle.hashCode()) % palettes.size]

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Vibrant diagonal gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                palette,
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        // Decorative translucent soft circles & clouds
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 255, 255, 255)
        }
        canvas.drawCircle(sizePx * 0.16f, sizePx * 0.2f, sizePx * 0.18f, decoPaint)
        canvas.drawCircle(sizePx * 0.86f, sizePx * 0.78f, sizePx * 0.24f, decoPaint)
        canvas.drawCircle(sizePx * 0.82f, sizePx * 0.18f, sizePx * 0.1f, decoPaint)
        canvas.drawCircle(sizePx * 0.18f, sizePx * 0.84f, sizePx * 0.12f, decoPaint)

        // Simple original 5-point stars (no logos/characters)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 255, 223, 102)
        }
        drawStar(canvas, sizePx * 0.24f, sizePx * 0.22f, sizePx * 0.042f, starPaint)
        drawStar(canvas, sizePx * 0.78f, sizePx * 0.24f, sizePx * 0.032f, starPaint)
        drawStar(canvas, sizePx * 0.5f, sizePx * 0.17f, sizePx * 0.05f, starPaint)
        drawStar(canvas, sizePx * 0.75f, sizePx * 0.77f, sizePx * 0.03f, starPaint)

        // Center soft pill frame for the song title
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, 12, 12, 34)
        }
        val margin = sizePx * 0.09f
        canvas.drawRoundRect(
            margin, sizePx * 0.28f, sizePx - margin, sizePx * 0.74f,
            48f, 48f, cardPaint,
        )

        // Title text using StaticLayout for proper Arabic RTL wrapping
        val textWidth = (sizePx - margin * 2.6f).toInt().coerceAtLeast(100)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (songTitle.length > 34) sizePx * 0.068f else sizePx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 3f, Color.argb(140, 0, 0, 0))
        }
        val displayTitle = songTitle.trim().take(90)
        val layout = StaticLayout.Builder.obtain(displayTitle, 0, displayTitle.length, textPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(10f, 1.05f)
            .setMaxLines(4)
            .build()

        canvas.save()
        val tx = (sizePx - textWidth) / 2f
        val ty = (sizePx * 0.51f) - (layout.height / 2f)
        canvas.translate(tx, ty)
        layout.draw(canvas)
        canvas.restore()

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE169")
            textSize = sizePx * 0.042f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("بدون موسيقى", sizePx / 2f, sizePx * 0.86f, badgePaint)

        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, outerR: Float, paint: Paint) {
        val innerR = outerR * 0.45f
        val path = Path()
        for (i in 0 until 10) {
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (Math.cos(angle) * r).toFloat()
            val y = cy + (Math.sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }
}
