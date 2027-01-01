package com.example.data.network

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YouTubeOEmbedInfo(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String,
    val authorName: String,
)

data class PlaylistPreviewItem(
    val info: YouTubeOEmbedInfo,
    val isDuplicate: Boolean = false,
    val selected: Boolean = !isDuplicate,
)

data class YouTubePlaylistFetchResult(
    val items: List<PlaylistPreviewItem>,
    val skippedPrivateOrDeletedCount: Int,
    val duplicateCount: Int,
    val pagesFetched: Int,
)

object YouTubeHelper {
    private val videoIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")
    private val playlistIdRegex = Regex("^[a-zA-Z0-9_-]{10,64}$")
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
        .readTimeout(12, TimeUnit.SECONDS)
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

    fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (playlistIdRegex.matches(trimmed) && (trimmed.startsWith("PL") || trimmed.startsWith("UU") || trimmed.startsWith("OL"))) {
            return trimmed
        }
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.lowercase() ?: return null
        if (host !in allowedHosts) return null
        val listParam = parsed.getQueryParameter("list")?.trim() ?: return null
        return listParam.takeIf { playlistIdRegex.matches(it) }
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

    /**
     * Fetches public YouTube playlist entries using YouTube's public Atom RSS feed
     * (no API key or secret required).
     */
    suspend fun fetchPlaylistEntries(playlistUrlOrId: String): Result<List<YouTubeOEmbedInfo>> =
        withContext(Dispatchers.IO) {
            val playlistId = extractPlaylistId(playlistUrlOrId)
                ?: return@withContext Result.failure(IllegalArgumentException("رابط قائمة تشغيل يوتيوب غير صالح"))

            val feedUrl = "https://www.youtube.com/feeds/videos.xml?playlist_id=$playlistId"
            val request = Request.Builder()
                .url(feedUrl)
                .header("Accept", "application/atom+xml, application/xml, text/xml")
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر جلب قائمة التشغيل العامة (${response.code}) — يمكنك لصق الروابط مباشرة بالأسفل")
                    }
                    val xml = response.body?.string().orEmpty()
                    val parsed = parseYouTubePlaylistXml(xml)
                    if (parsed.isEmpty()) {
                        throw IllegalStateException("لم يتم العثور على مقاطع في قائمة التشغيل")
                    }
                    parsed
                }
            }
        }

    /**
     * Fetches ALL items from a YouTube playlist using YouTube Data API v3 (playlistItems)
     * with full nextPageToken pagination using the admin's own device-encrypted API key.
     * Automatically skips Private / Deleted videos and flags duplicates already in the catalog.
     */
    suspend fun fetchPlaylistItemsWithApiKey(
        playlistUrlOrId: String,
        apiKey: String,
        existingVideoIds: Set<String>,
    ): Result<YouTubePlaylistFetchResult> = withContext(Dispatchers.IO) {
        val playlistId = extractPlaylistId(playlistUrlOrId)
            ?: return@withContext Result.failure(IllegalArgumentException("رابط قائمة تشغيل يوتيوب غير صالح"))
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال مفتاح YouTube Data API v3 أولاً"))
        }

        val normalizedExisting = existingVideoIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val seenInPlaylist = mutableSetOf<String>()
        val results = mutableListOf<PlaylistPreviewItem>()
        var skippedPrivateOrDeleted = 0
        var duplicateCount = 0
        var pagesFetched = 0
        var nextPageToken: String? = null
        val maxPages = 40 // Safety cap (~2,000 videos)

        runCatching {
            val encodedPlaylist = URLEncoder.encode(playlistId, "UTF-8")
            val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")

            do {
                val pageParam = if (!nextPageToken.isNullOrBlank()) {
                    "&pageToken=${URLEncoder.encode(nextPageToken, "UTF-8")}"
                } else {
                    ""
                }
                val url = "https://www.googleapis.com/youtube/v3/playlistItems" +
                    "?part=snippet,status&playlistId=$encodedPlaylist&maxResults=50&key=$encodedKey$pageParam"

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()

                val pageJson = client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMessage = runCatching {
                            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                        }.getOrDefault("")
                        val detail = if (apiMessage.isNotBlank()) " — $apiMessage" else ""
                        throw IllegalStateException("فشل جلب قائمة التشغيل من YouTube API (${response.code})$detail")
                    }
                    JSONObject(body)
                }

                pagesFetched++
                val arr = pageJson.optJSONArray("items")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val status = item.optJSONObject("status")
                        val resourceId = snippet.optJSONObject("resourceId")
                        val videoId = resourceId?.optString("videoId").orEmpty().trim()
                        val rawTitle = snippet.optString("title", "").trim()
                        val privacyStatus = status?.optString("privacyStatus", "").orEmpty().lowercase()

                        val isPrivateOrDeleted = videoId.isEmpty() ||
                            !videoIdRegex.matches(videoId) ||
                            rawTitle.equals("Private video", ignoreCase = true) ||
                            rawTitle.equals("Deleted video", ignoreCase = true) ||
                            privacyStatus == "private" ||
                            privacyStatus == "privacystatusunspecified"

                        if (isPrivateOrDeleted) {
                            skippedPrivateOrDeleted++
                            continue
                        }

                        if (!seenInPlaylist.add(videoId)) {
                            duplicateCount++
                            continue
                        }

                        val isDupInCatalog = videoId in normalizedExisting
                        if (isDupInCatalog) {
                            duplicateCount++
                        }

                        val thumbs = snippet.optJSONObject("thumbnails")
                        val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                            ?: thumbs?.optJSONObject("medium")?.optString("url")
                                ?.takeIf { it.isNotBlank() }
                            ?: thumbs?.optJSONObject("default")?.optString("url")
                                ?.takeIf { it.isNotBlank() }
                            ?: defaultThumbnailUrl(videoId)

                        val author = snippet.optString("videoOwnerChannelTitle")
                            .ifBlank { snippet.optString("channelTitle", "") }

                        results.add(
                            PlaylistPreviewItem(
                                info = YouTubeOEmbedInfo(
                                    videoId = videoId,
                                    title = rawTitle.ifBlank { "نشيد ($videoId)" },
                                    thumbnailUrl = thumbUrl,
                                    authorName = author,
                                ),
                                isDuplicate = isDupInCatalog,
                                selected = !isDupInCatalog,
                            ),
                        )
                    }
                }

                nextPageToken = pageJson.optString("nextPageToken", "").takeIf { it.isNotBlank() }
            } while (nextPageToken != null && pagesFetched < maxPages)

            YouTubePlaylistFetchResult(
                items = results,
                skippedPrivateOrDeletedCount = skippedPrivateOrDeleted,
                duplicateCount = duplicateCount,
                pagesFetched = pagesFetched,
            )
        }
    }

    suspend fun fetchBatchMetadata(rawLines: String): List<YouTubeOEmbedInfo> =
        withContext(Dispatchers.IO) {
            val tokens = rawLines
                .split('\n', '\r', ',', '،', ' ')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(30)

            val results = mutableListOf<YouTubeOEmbedInfo>()
            val seenIds = mutableSetOf<String>()

            for (token in tokens) {
                val vid = extractVideoId(token) ?: continue
                if (!seenIds.add(vid)) continue
                val meta = fetchOEmbedMetadata(vid).getOrElse {
                    YouTubeOEmbedInfo(
                        videoId = vid,
                        title = "نشيد جديد ($vid)",
                        thumbnailUrl = defaultThumbnailUrl(vid),
                        authorName = "",
                    )
                }
                results.add(meta)
            }
            results
        }

    private fun parseYouTubePlaylistXml(xml: String): List<YouTubeOEmbedInfo> {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val items = mutableListOf<YouTubeOEmbedInfo>()
        var inEntry = false
        var channelAuthor = ""
        var currentVideoId = ""
        var currentTitle = ""
        var currentAuthor = ""
        var inAuthor = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tagName = parser.name
                    when {
                        tagName == "entry" -> {
                            inEntry = true
                            currentVideoId = ""
                            currentTitle = ""
                            currentAuthor = ""
                        }
                        tagName == "author" -> inAuthor = true
                        inEntry && tagName == "videoId" -> {
                            currentVideoId = parser.nextText().trim()
                        }
                        inEntry && tagName == "title" -> {
                            val text = parser.nextText().trim()
                            if (currentTitle.isEmpty()) currentTitle = text
                        }
                        inAuthor && tagName == "name" -> {
                            val name = parser.nextText().trim()
                            if (inEntry) currentAuthor = name else channelAuthor = name
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tagName = parser.name
                    if (tagName == "author") {
                        inAuthor = false
                    } else if (tagName == "entry" && inEntry) {
                        inEntry = false
                        if (videoIdRegex.matches(currentVideoId)) {
                            items.add(
                                YouTubeOEmbedInfo(
                                    videoId = currentVideoId,
                                    title = currentTitle.ifBlank { "نشيد ($currentVideoId)" },
                                    thumbnailUrl = defaultThumbnailUrl(currentVideoId),
                                    authorName = currentAuthor.ifBlank { channelAuthor },
                                ),
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return items
    }
}
