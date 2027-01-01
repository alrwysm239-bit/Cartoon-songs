package com.example.data.network

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YouTubeOEmbedInfo(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String,
    val authorName: String,
)

object YouTubeHelper {
    private val videoIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")
    private val allowedHosts = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "youtu.be",
        "www.youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com",
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (videoIdRegex.matches(trimmed)) return trimmed

        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.lowercase() ?: return null
        if (host !in allowedHosts) return null

        if (host.contains("youtu.be")) {
            val seg = parsed.pathSegments.firstOrNull()
            return seg?.takeIf { videoIdRegex.matches(it) }
        }

        val queryV = parsed.getQueryParameter("v")
        if (queryV != null && videoIdRegex.matches(queryV)) {
            return queryV
        }

        val segments = parsed.pathSegments
        if (segments.size >= 2 && segments[0] in setOf("embed", "shorts", "live", "v")) {
            val candidate = segments[1]
            if (videoIdRegex.matches(candidate)) return candidate
        }
        return null
    }

    fun canonicalWatchUrl(videoId: String): String =
        "https://www.youtube.com/watch?v=$videoId"

    fun defaultThumbnailUrl(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    suspend fun fetchOEmbedMetadata(youtubeUrlOrId: String): Result<YouTubeOEmbedInfo> =
        withContext(Dispatchers.IO) {
            val videoId = extractVideoId(youtubeUrlOrId)
                ?: return@withContext Result.failure(IllegalArgumentException("رابط يوتيوب غير صالح"))

            val watchUrl = canonicalWatchUrl(videoId)
            val encoded = URLEncoder.encode(watchUrl, "UTF-8")
            val oembedUrl = "https://www.youtube.com/oembed?url=$encoded&format=json"

            val request = Request.Builder()
                .url(oembedUrl)
                .header("Accept", "application/json")
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر جلب بيانات الفيديو (${response.code})")
                    }
                    val body = response.body?.string() ?: "{}"
                    val json = JSONObject(body)
                    YouTubeOEmbedInfo(
                        videoId = videoId,
                        title = json.optString("title", ""),
                        thumbnailUrl = json.optString("thumbnail_url", defaultThumbnailUrl(videoId)),
                        authorName = json.optString("author_name", ""),
                    )
                }
            }
        }
}
