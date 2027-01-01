package com.example.data.network

import com.example.BuildConfig
import com.example.data.model.AdminSession
import com.example.data.model.AppAnnouncement
import com.example.data.model.Category
import com.example.data.model.ReportItem
import com.example.data.model.Song
import com.example.data.model.SongMediaType
import com.example.data.model.SuggestionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

class SupabaseRepository {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("your-project") &&
            anonKey.isNotBlank() &&
            anonKey != "your-supabase-anon-key"

    private fun Request.Builder.supabaseHeaders(bearerToken: String = anonKey): Request.Builder {
        return header("apikey", anonKey)
            .header("Authorization", "Bearer $bearerToken")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
    }

    class SupabaseHttpException(
        val code: Int,
        override val message: String,
    ) : IllegalStateException(message)

    private fun parseSupabaseError(body: String, fallback: String): String {
        val trimmed = body.trim()
        if (trimmed.isBlank()) return fallback
        return runCatching {
            val obj = JSONObject(trimmed)
            val msg = listOf(
                obj.optString("message"),
                obj.optString("error_description"),
                obj.optString("msg"),
                obj.optString("error"),
            ).firstOrNull { it.isNotBlank() && it != "null" }
            val details = obj.optString("details").takeIf { it.isNotBlank() && it != "null" }
            val hint = obj.optString("hint").takeIf { it.isNotBlank() && it != "null" }
            val code = obj.optString("code").takeIf { it.isNotBlank() && it != "null" }
            buildString {
                if (code != null) append("[$code] ")
                append(msg ?: fallback)
                if (details != null) append(" — $details")
                if (hint != null) append(" (تلميح: $hint)")
            }
        }.getOrElse {
            val plain = trimmed.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
            if (plain.isNotBlank()) "$fallback: ${plain.take(180)}" else fallback
        }
    }

    suspend fun fetchCategories(bearerToken: String = anonKey): Result<List<Category>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/categories?select=id,name,color,sort_order&order=sort_order.asc,name.asc")
            .supabaseHeaders(bearerToken)
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(
                        parseSupabaseError(body, "خطأ في جلب الأقسام (${response.code})")
                    )
                }
                parseCategories(JSONArray(body))
            }
        }
    }

    suspend fun fetchPublishedSongs(): Result<List<Song>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        fetchSongsWithFallback(
            queries = listOf(
                "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,source,track_url,audio_url,audio_storage_path,lyrics,synced_lyrics&published=eq.true&order=sort_order.asc,created_at.desc",
                "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,audio_url,audio_storage_path,lyrics,synced_lyrics&published=eq.true&order=sort_order.asc,created_at.desc",
                "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,audio_url,audio_storage_path,lyrics&published=eq.true&order=sort_order.asc,created_at.desc",
                "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at&published=eq.true&order=sort_order.asc,created_at.desc",
            ),
            bearerToken = anonKey,
            errorPrefix = "خطأ في جلب الأناشيد",
        )
    }

    suspend fun incrementSongPlay(songId: String) {
        withContext(Dispatchers.IO) {
            if (!isConfigured || songId.isBlank()) return@withContext
            val payload = JSONObject().put("p_song_id", songId).toString()
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/increment_song_play")
                .supabaseHeaders()
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            runCatching { client.newCall(request).execute().close() }
        }
    }

    suspend fun fetchActiveAnnouncements(): Result<List<AppAnnouncement>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(emptyList())
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/announcements?select=id,title,message,expires_at,active,created_at&active=eq.true&order=created_at.desc")
            .supabaseHeaders()
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.code == 404 || response.code == 400) {
                    return@use emptyList()
                }
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("خطأ في جلب الإعلانات (${response.code})")
                }
                parseAnnouncements(JSONArray(body)).filter { it.isCurrentlyActive() }
            }
        }
    }

    suspend fun submitReport(songId: String, reason: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            val safeReason = reason.trim().take(500)
            val payload = JSONObject()
                .put("song_id", songId)
                .put("reason", safeReason)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/rest/v1/reports")
                .supabaseHeaders()
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر إرسال البلاغ (${response.code})")
                    }
                }
            }
        }

    suspend fun submitSuggestion(title: String, notes: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            val safeTitle = title.trim().take(200)
            val safeNotes = notes.trim().take(500)
            val payload = JSONObject()
                .put("title", safeTitle)
                .put("notes", safeNotes.ifBlank { JSONObject.NULL })
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/rest/v1/suggestions")
                .supabaseHeaders()
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر إرسال الاقتراح (${response.code})")
                    }
                }
            }
        }

    suspend fun signInAdmin(email: String, password: String): Result<AdminSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("يرجى إعداد مفاتيح Supabase أولاً"))
            }
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .toString()

            val authRequest = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .supabaseHeaders()
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                val authSession = client.newCall(authRequest).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw SupabaseHttpException(
                            response.code,
                            parseSupabaseError(body, "بيانات الدخول غير صحيحة أو الحساب غير مفعّل (${response.code})"),
                        )
                    }
                    val json = JSONObject(body)
                    val accessToken = json.getString("access_token")
                    val refreshToken = json.optString("refresh_token", "")
                    val expiresInSec = json.optLong("expires_in", 3600L).coerceAtLeast(60L)
                    val expiresAt = json.optLong("expires_at", 0L).let { rawSec ->
                        if (rawSec > 0L) rawSec * 1000L else System.currentTimeMillis() + expiresInSec * 1000L
                    }
                    val userObj = json.getJSONObject("user")
                    AdminSession(
                        accessToken = accessToken,
                        userId = userObj.getString("id"),
                        email = userObj.optString("email", email.trim()),
                        refreshToken = refreshToken,
                        expiresAtMillis = expiresAt,
                    )
                }

                // Verify user exists in public.admins (enforced by RLS policy "own admin row")
                val adminCheck = Request.Builder()
                    .url("$baseUrl/rest/v1/admins?select=user_id&user_id=eq.${authSession.userId}")
                    .supabaseHeaders(authSession.accessToken)
                    .get()
                    .build()

                client.newCall(adminCheck).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw SupabaseHttpException(
                            response.code,
                            parseSupabaseError(body, "فشل التحقق من صلاحية المشرف (${response.code})"),
                        )
                    }
                    val arr = JSONArray(body)
                    if (arr.length() == 0) {
                        throw IllegalStateException("هذا الحساب غير مسجل في جدول المشرفين (admins)")
                    }
                }

                authSession
            }
        }

    suspend fun refreshAdminSession(current: AdminSession): Result<AdminSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            }
            if (current.refreshToken.isBlank()) {
                return@withContext Result.failure(
                    SupabaseHttpException(401, "انتهت جلسة الأدمن، يرجى تسجيل الدخول مرة أخرى"),
                )
            }
            val payload = JSONObject()
                .put("refresh_token", current.refreshToken)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                .supabaseHeaders()
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw SupabaseHttpException(
                            response.code,
                            parseSupabaseError(body, "انتهت جلسة الأدمن وتعذر تجديدها (${response.code})"),
                        )
                    }
                    val json = JSONObject(body)
                    val newAccessToken = json.getString("access_token")
                    val newRefreshToken = json.optString("refresh_token", current.refreshToken)
                        .ifBlank { current.refreshToken }
                    val expiresInSec = json.optLong("expires_in", 3600L).coerceAtLeast(60L)
                    val expiresAt = json.optLong("expires_at", 0L).let { rawSec ->
                        if (rawSec > 0L) rawSec * 1000L else System.currentTimeMillis() + expiresInSec * 1000L
                    }
                    val userObj = json.optJSONObject("user")
                    current.copy(
                        accessToken = newAccessToken,
                        refreshToken = newRefreshToken,
                        expiresAtMillis = expiresAt,
                        userId = userObj?.optString("id", current.userId)?.ifBlank { current.userId } ?: current.userId,
                        email = userObj?.optString("email", current.email)?.ifBlank { current.email } ?: current.email,
                    )
                }
            }
        }

    suspend fun fetchAllSongsAdmin(accessToken: String): Result<List<Song>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            fetchSongsWithFallback(
                queries = listOf(
                    "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,source,track_url,audio_url,audio_storage_path,lyrics,synced_lyrics&order=sort_order.asc,created_at.desc",
                    "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,audio_url,audio_storage_path,lyrics,synced_lyrics&order=sort_order.asc,created_at.desc",
                    "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at,play_count,media_type,audio_url,audio_storage_path,lyrics&order=sort_order.asc,created_at.desc",
                    "$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at&order=sort_order.asc,created_at.desc",
                ),
                bearerToken = accessToken,
                errorPrefix = "خطأ في جلب أناشيد لوحة التحكم",
            )
        }

    private fun fetchSongsWithFallback(
        queries: List<String>,
        bearerToken: String,
        errorPrefix: String,
    ): Result<List<Song>> = runCatching {
        var lastError = "$errorPrefix (400)"
        for (query in queries) {
            val req = Request.Builder().url(query).supabaseHeaders(bearerToken).get().build()
            client.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    return@runCatching parseSongs(JSONArray(body))
                }
                if (response.code != 400) {
                    throw IllegalStateException(
                        parseSupabaseError(body, "$errorPrefix (${response.code})")
                    )
                }
                lastError = parseSupabaseError(body, "$errorPrefix (${response.code})")
            }
        }
        throw IllegalStateException(lastError)
    }

    suspend fun upsertSongAdmin(accessToken: String, song: Song, isNew: Boolean): Result<Song> =
        withContext(Dispatchers.IO) {
            if (song.published && !song.noMusic) {
                return@withContext Result.failure(
                    IllegalArgumentException("لا يمكن نشر النشيد قبل تأكيد خلوه من الموسيقى")
                )
            }
            if (song.isAudioFile) {
                if (song.audioUrl.isNullOrBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("يرجى رفع الملف الصوتي أو إدخال رابطه")
                    )
                }
                if (song.sourcePermission.isNullOrBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("حقل المصدر والإذن إلزامي للملفات الصوتية")
                    )
                }
            }
            if (song.isSoundCloud) {
                if (song.trackUrl.isNullOrBlank() || !com.example.ui.components.isValidSoundCloudUrl(song.trackUrl)) {
                    return@withContext Result.failure(
                        IllegalArgumentException("رابط مقطع SoundCloud غير صالح")
                    )
                }
            }
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))

            // If marking this song as featured ("نشيد اليوم"), clear featured on other songs first
            if (song.featured) {
                val clearJson = JSONObject().put("featured", false).toString()
                val clearReq = Request.Builder()
                    .url(
                        if (isNew || song.id.isBlank()) {
                            "$baseUrl/rest/v1/songs?featured=eq.true"
                        } else {
                            "$baseUrl/rest/v1/songs?featured=eq.true&id=neq.${song.id}"
                        }
                    )
                    .supabaseHeaders(accessToken)
                    .patch(clearJson.toRequestBody(jsonMediaType))
                    .build()
                runCatching { client.newCall(clearReq).execute().close() }
            }

            val resolvedSource = when {
                song.isSoundCloud -> "soundcloud"
                song.isAudioFile -> "audio"
                else -> "youtube"
            }

            val json = JSONObject().apply {
                if (song.categoryId.isNullOrBlank()) {
                    put("category_id", JSONObject.NULL)
                } else {
                    put("category_id", song.categoryId)
                }
                put("title", song.title.trim())
                if (song.isYouTube) {
                    put("youtube_id", song.youtubeId.trim())
                } else {
                    put("youtube_id", song.youtubeId.trim())
                }
                put("thumbnail_url", song.thumbnailUrl?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("keywords", song.keywords?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("source_permission", song.sourcePermission?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("no_music", song.noMusic)
                put("published", song.published)
                put("featured", song.featured)
                put("sort_order", song.sortOrder)
                put("media_type", resolvedSource)
                put("source", resolvedSource)
                put("track_url", if (song.isSoundCloud) song.trackUrl?.trim() else JSONObject.NULL)
                put("audio_url", if (song.isAudioFile) song.audioUrl?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL else JSONObject.NULL)
                put("audio_storage_path", if (song.isAudioFile) song.audioStoragePath?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL else JSONObject.NULL)
                put("lyrics", song.lyrics?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                if (!song.syncedLyrics.isNullOrBlank()) {
                    runCatching { JSONArray(song.syncedLyrics) }.getOrNull()?.let { arr ->
                        put("synced_lyrics", arr)
                    }
                }
            }

            fun buildSaveRequest(payloadObj: JSONObject): Request = if (isNew) {
                Request.Builder()
                    .url("$baseUrl/rest/v1/songs")
                    .supabaseHeaders(accessToken)
                    .header("Prefer", "return=representation")
                    .post(payloadObj.toString().toRequestBody(jsonMediaType))
                    .build()
            } else {
                Request.Builder()
                    .url("$baseUrl/rest/v1/songs?id=eq.${URLEncoder.encode(song.id, "UTF-8")}")
                    .supabaseHeaders(accessToken)
                    .header("Prefer", "return=representation")
                    .patch(payloadObj.toString().toRequestBody(jsonMediaType))
                    .build()
            }

            runCatching {
                val payloadAttempts = buildList {
                    add(json)
                    if (json.has("synced_lyrics")) {
                        add(JSONObject(json.toString()).apply { remove("synced_lyrics") })
                    }
                    if (json.has("source") || json.has("track_url")) {
                        add(JSONObject(json.toString()).apply {
                            remove("synced_lyrics")
                            remove("source")
                            remove("track_url")
                        })
                    }
                }
                var lastErr = "تعذر حفظ النشيد — تأكد من تنفيذ التحديث SQL الإضافي"
                for (attempt in payloadAttempts) {
                    client.newCall(buildSaveRequest(attempt)).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (response.isSuccessful) {
                            val arr = JSONArray(body)
                            return@runCatching if (arr.length() > 0) parseSongs(arr).first() else song.copy(source = resolvedSource)
                        }
                        lastErr = parseSupabaseError(body, "تعذر حفظ النشيد (${response.code}) — تأكد من تنفيذ التحديث SQL الإضافي")
                        if (response.code != 400) {
                            throw IllegalStateException(lastErr)
                        }
                    }
                }
                throw IllegalStateException(lastErr)
            }
        }

    data class UploadedAudioResult(
        val storagePath: String,
        val publicUrl: String,
    )

    suspend fun uploadAudioFileAdmin(
        accessToken: String,
        originalFileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): Result<UploadedAudioResult> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        if (bytes.isEmpty()) return@withContext Result.failure(IllegalArgumentException("الملف الصوتي فارغ"))
        val ext = originalFileName.substringAfterLast('.', "mp3")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .ifBlank { "mp3" }
        val storagePath = "audio/${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
        val encodedPath = storagePath.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8") }
        val safeMime = mimeType.ifBlank { "audio/mpeg" }.toMediaType()

        val request = Request.Builder()
            .url("$baseUrl/storage/v1/object/nasheed-audio/$encodedPath")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $accessToken")
            .header("x-upsert", "true")
            .post(bytes.toRequestBody(safeMime))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SupabaseHttpException(
                        response.code,
                        parseSupabaseError(body, "فشل رفع الملف الصوتي (${response.code}) — تأكد من تنفيذ SQL التحديث"),
                    )
                }
                val publicUrl = "$baseUrl/storage/v1/object/public/nasheed-audio/$storagePath"
                UploadedAudioResult(storagePath = storagePath, publicUrl = publicUrl)
            }
        }
    }

    suspend fun uploadCoverImageAdmin(
        accessToken: String,
        originalFileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): Result<UploadedAudioResult> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        if (bytes.isEmpty()) return@withContext Result.failure(IllegalArgumentException("صورة الغلاف فارغة"))
        val ext = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> originalFileName.substringAfterLast('.', "jpg")
                .lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank { "jpg" }
        }
        val storagePath = "covers/${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
        val encodedPath = storagePath.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8") }
        val safeMime = mimeType.ifBlank { "image/jpeg" }.toMediaType()

        val request = Request.Builder()
            .url("$baseUrl/storage/v1/object/nasheed-audio/$encodedPath")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $accessToken")
            .header("x-upsert", "true")
            .post(bytes.toRequestBody(safeMime))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SupabaseHttpException(
                        response.code,
                        parseSupabaseError(body, "فشل رفع صورة الغلاف (${response.code}) — نفّذ migration_v5.sql لدعم الصور"),
                    )
                }
                val publicUrl = "$baseUrl/storage/v1/object/public/nasheed-audio/$storagePath"
                UploadedAudioResult(storagePath = storagePath, publicUrl = publicUrl)
            }
        }
    }

    suspend fun deleteAudioFileAdmin(accessToken: String, storagePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || storagePath.isBlank()) return@withContext Result.success(Unit)
            val cleanPath = storagePath.trimStart('/')
            val encodedPath = cleanPath.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8") }
            val request = Request.Builder()
                .url("$baseUrl/storage/v1/object/nasheed-audio/$encodedPath")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            runCatching {
                client.newCall(request).execute().close()
            }
        }

    suspend fun deleteSongAdmin(
        accessToken: String,
        songId: String,
        audioStoragePath: String? = null,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/songs?id=eq.$songId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حذف النشيد (${response.code})")
                    }
                }
                if (!audioStoragePath.isNullOrBlank()) {
                    deleteAudioFileAdmin(accessToken, audioStoragePath)
                }
            }
        }

    suspend fun bulkUpdateSongsBatchAdmin(
        accessToken: String,
        songIds: List<String>,
        fields: JSONObject,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanIds = songIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return@withContext Result.success(0)
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val inList = cleanIds.joinToString(",") { URLEncoder.encode(it, "UTF-8") }
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/songs?id=in.($inList)&select=id")
            .supabaseHeaders(accessToken)
            .header("Prefer", "return=representation")
            .patch(fields.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SupabaseHttpException(
                        response.code,
                        parseSupabaseError(body, "تعذر تحديث الأناشيد المحددة (${response.code})"),
                    )
                }
                val updatedArr = runCatching { JSONArray(body) }.getOrNull()
                if (updatedArr != null) updatedArr.length() else cleanIds.size
            }
        }
    }

    suspend fun bulkUpdateSongsAdmin(
        accessToken: String,
        songIds: List<String>,
        fields: JSONObject,
        batchSize: Int = BULK_BATCH_SIZE,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val chunks = songIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().chunked(batchSize.coerceAtLeast(1))
        if (chunks.isEmpty()) return@withContext Result.success(0)
        var totalUpdated = 0
        for (chunk in chunks) {
            val res = bulkUpdateSongsBatchAdmin(accessToken, chunk, fields)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            totalUpdated += res.getOrDefault(0)
        }
        Result.success(totalUpdated)
    }

    suspend fun bulkDeleteSongsBatchAdmin(
        accessToken: String,
        songs: List<Song>,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val cleanSongs = songs.filter { it.id.isNotBlank() }.distinctBy { it.id }
        if (cleanSongs.isEmpty()) return@withContext Result.success(emptyList())
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val inList = cleanSongs.joinToString(",") { URLEncoder.encode(it.id.trim(), "UTF-8") }
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/songs?id=in.($inList)&select=id")
            .supabaseHeaders(accessToken)
            .header("Prefer", "return=representation")
            .delete()
            .build()
        runCatching {
            val deletedIds = client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SupabaseHttpException(
                        response.code,
                        parseSupabaseError(body, "تعذر حذف الأناشيد المحددة (${response.code})"),
                    )
                }
                val arr = runCatching { JSONArray(body) }.getOrNull()
                if (arr != null) {
                    buildList {
                        for (i in 0 until arr.length()) {
                            val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                            if (id.isNotBlank()) add(id)
                        }
                    }
                } else {
                    cleanSongs.map { it.id }
                }
            }
            val deletedSet = deletedIds.toSet()
            cleanSongs
                .filter { it.id in deletedSet }
                .mapNotNull { it.audioStoragePath?.takeIf(String::isNotBlank) }
                .forEach { path -> deleteAudioFileAdmin(accessToken, path) }
            deletedIds
        }
    }

    suspend fun bulkDeleteSongsAdmin(
        accessToken: String,
        songs: List<Song>,
        batchSize: Int = BULK_BATCH_SIZE,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val chunks = songs.filter { it.id.isNotBlank() }.distinctBy { it.id }.chunked(batchSize.coerceAtLeast(1))
        if (chunks.isEmpty()) return@withContext Result.success(0)
        var totalDeleted = 0
        for (chunk in chunks) {
            val res = bulkDeleteSongsBatchAdmin(accessToken, chunk)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            totalDeleted += res.getOrDefault(emptyList()).size
        }
        Result.success(totalDeleted)
    }

    companion object {
        const val BULK_BATCH_SIZE = 50
    }

    suspend fun updateSongsSortOrderAdmin(
        accessToken: String,
        orderPairs: List<Pair<String, Int>>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (orderPairs.isEmpty()) return@withContext Result.success(Unit)
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        runCatching {
            for ((songId, sortOrder) in orderPairs) {
                val payload = JSONObject().put("sort_order", sortOrder).toString()
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/songs?id=eq.$songId")
                    .supabaseHeaders(accessToken)
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حفظ الترتيب (${response.code})")
                    }
                }
            }
        }
    }

    suspend fun upsertCategoryAdmin(
        accessToken: String,
        category: Category,
        isNew: Boolean,
    ): Result<Category> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val trimmedName = category.name.trim()
        if (trimmedName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال اسم القسم"))
        }
        if (!isNew && category.id.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("معرّف القسم غير صالح"))
        }
        val json = JSONObject().apply {
            put("name", trimmedName)
            put("color", category.color?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
            put("sort_order", category.sortOrder)
        }

        val request = if (isNew) {
            Request.Builder()
                .url("$baseUrl/rest/v1/categories")
                .supabaseHeaders(accessToken)
                .header("Prefer", "return=representation")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()
        } else {
            val encodedId = URLEncoder.encode(category.id, "UTF-8")
            Request.Builder()
                .url("$baseUrl/rest/v1/categories?id=eq.$encodedId")
                .supabaseHeaders(accessToken)
                .header("Prefer", "return=representation")
                .patch(json.toString().toRequestBody(jsonMediaType))
                .build()
        }

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val friendly = when (response.code) {
                        409 -> "يوجد قسم بهذا الاسم مسبقاً"
                        401, 403 -> "ليس لديك صلاحية تعديل الأقسام (تأكد من تسجيل الدخول كأدمن)"
                        else -> parseSupabaseError(body, "تعذر حفظ القسم (${response.code})")
                    }
                    throw IllegalStateException(friendly)
                }
                val arr = JSONArray(body)
                if (arr.length() > 0) parseCategories(arr).first() else category.copy(name = trimmedName)
            }
        }
    }

    suspend fun reorderCategoriesAdmin(
        accessToken: String,
        orderPairs: List<Pair<String, Int>>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        runCatching {
            for ((categoryId, sortOrder) in orderPairs) {
                if (categoryId.isBlank()) continue
                val encodedId = URLEncoder.encode(categoryId, "UTF-8")
                val payload = JSONObject().put("sort_order", sortOrder).toString()
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/categories?id=eq.$encodedId")
                    .supabaseHeaders(accessToken)
                    .patch(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        throw IllegalStateException(
                            parseSupabaseError(body, "تعذر تحديث ترتيب الأقسام (${response.code})")
                        )
                    }
                }
            }
        }
    }

    suspend fun deleteCategoryAdmin(accessToken: String, categoryId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val encodedId = URLEncoder.encode(categoryId, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/categories?id=eq.$encodedId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val friendly = when (response.code) {
                            401, 403 -> "ليس لديك صلاحية حذف الأقسام"
                            else -> parseSupabaseError(body, "تعذر حذف القسم (${response.code})")
                        }
                        throw IllegalStateException(friendly)
                    }
                }
            }
        }

    suspend fun fetchReportsAdmin(accessToken: String): Result<List<ReportItem>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/reports?select=id,song_id,reason,created_at&order=created_at.desc")
                .supabaseHeaders(accessToken)
                .get()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر جلب البلاغات (${response.code})")
                    }
                    val arr = JSONArray(body)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                ReportItem(
                                    id = obj.getString("id"),
                                    songId = obj.optString("song_id").takeIf { it.isNotBlank() && it != "null" },
                                    reason = obj.optString("reason", ""),
                                    createdAt = obj.optString("created_at", ""),
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun deleteReportAdmin(accessToken: String, reportId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/reports?id=eq.$reportId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حذف البلاغ (${response.code})")
                    }
                }
            }
        }

    suspend fun fetchSuggestionsAdmin(accessToken: String): Result<List<SuggestionItem>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(emptyList())
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/suggestions?select=id,title,notes,created_at&order=created_at.desc")
                .supabaseHeaders(accessToken)
                .get()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (response.code == 404 || response.code == 400) {
                        return@use emptyList()
                    }
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر جلب الاقتراحات (${response.code})")
                    }
                    val arr = JSONArray(body)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                SuggestionItem(
                                    id = obj.getString("id"),
                                    title = obj.optString("title", ""),
                                    notes = obj.optString("notes", "").let { if (it == "null") "" else it },
                                    createdAt = obj.optString("created_at", ""),
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun deleteSuggestionAdmin(accessToken: String, suggestionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/suggestions?id=eq.$suggestionId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حذف الاقتراح (${response.code})")
                    }
                }
            }
        }

    suspend fun fetchAnnouncementsAdmin(accessToken: String): Result<List<AppAnnouncement>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(emptyList())
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/announcements?select=id,title,message,expires_at,active,created_at&order=created_at.desc")
                .supabaseHeaders(accessToken)
                .get()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (response.code == 404 || response.code == 400) {
                        return@use emptyList()
                    }
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر جلب الإعلانات (${response.code})")
                    }
                    parseAnnouncements(JSONArray(body))
                }
            }
        }

    suspend fun upsertAnnouncementAdmin(
        accessToken: String,
        announcement: AppAnnouncement,
        isNew: Boolean,
    ): Result<AppAnnouncement> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val json = JSONObject().apply {
            put("title", announcement.title.trim())
            put("message", announcement.message.trim())
            put("expires_at", announcement.expiresAt.trim())
            put("active", announcement.active)
        }

        val request = if (isNew) {
            Request.Builder()
                .url("$baseUrl/rest/v1/announcements")
                .supabaseHeaders(accessToken)
                .header("Prefer", "return=representation")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()
        } else {
            Request.Builder()
                .url("$baseUrl/rest/v1/announcements?id=eq.${announcement.id}")
                .supabaseHeaders(accessToken)
                .header("Prefer", "return=representation")
                .patch(json.toString().toRequestBody(jsonMediaType))
                .build()
        }

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("تعذر حفظ الإعلان (${response.code}) — تأكد من تنفيذ migration_v2.sql")
                }
                val arr = JSONArray(body)
                if (arr.length() > 0) parseAnnouncements(arr).first() else announcement
            }
        }
    }

    suspend fun deleteAnnouncementAdmin(accessToken: String, announcementId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/announcements?id=eq.$announcementId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حذف الإعلان (${response.code})")
                    }
                }
            }
        }

    fun buildBackupJson(
        categories: List<Category>,
        songs: List<Song>,
        announcements: List<AppAnnouncement>,
    ): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("categories", JSONArray().apply {
            categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("color", c.color ?: JSONObject.NULL)
                    put("sort_order", c.sortOrder)
                })
            }
        })
        root.put("songs", JSONArray().apply {
            songs.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("category_id", s.categoryId ?: JSONObject.NULL)
                    put("title", s.title)
                    put("youtube_id", s.youtubeId)
                    put("thumbnail_url", s.thumbnailUrl ?: JSONObject.NULL)
                    put("keywords", s.keywords ?: JSONObject.NULL)
                    put("source_permission", s.sourcePermission ?: JSONObject.NULL)
                    put("no_music", s.noMusic)
                    put("published", s.published)
                    put("featured", s.featured)
                    put("sort_order", s.sortOrder)
                    put("play_count", s.playCount)
                    put("media_type", s.mediaType.rawValue)
                    put("source", s.source)
                    put("track_url", s.trackUrl ?: JSONObject.NULL)
                    put("audio_url", s.audioUrl ?: JSONObject.NULL)
                    put("audio_storage_path", s.audioStoragePath ?: JSONObject.NULL)
                    put("lyrics", s.lyrics ?: JSONObject.NULL)
                    put("synced_lyrics", s.syncedLyrics?.let { raw -> runCatching { JSONArray(raw) }.getOrNull() } ?: JSONObject.NULL)
                })
            }
        })
        root.put("announcements", JSONArray().apply {
            announcements.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("message", a.message)
                    put("expires_at", a.expiresAt)
                    put("active", a.active)
                })
            }
        })
        return root.toString(2)
    }

    data class ParsedBackup(
        val categories: List<Category>,
        val songs: List<Song>,
        val announcements: List<AppAnnouncement>,
    )

    fun parseBackupJson(rawJson: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(rawJson)
        val cats = root.optJSONArray("categories")?.let { parseCategories(it) } ?: emptyList()
        val songs = root.optJSONArray("songs")?.let { parseSongs(it) } ?: emptyList()
        val announcements = root.optJSONArray("announcements")?.let { parseAnnouncements(it) } ?: emptyList()
        if (cats.isEmpty() && songs.isEmpty() && announcements.isEmpty()) {
            throw IllegalArgumentException("ملف النسخة الاحتياطية لا يحتوي على بيانات صالحة")
        }
        ParsedBackup(cats, songs, announcements)
    }

    private fun parseCategories(arr: JSONArray): List<Category> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                Category(
                    id = obj.optString("id", "cat-$i"),
                    name = obj.optString("name", ""),
                    color = obj.optString("color").takeIf { it.isNotBlank() && it != "null" },
                    sortOrder = obj.optInt("sort_order", 0),
                )
            )
        }
    }.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))

    private fun parseSongs(arr: JSONArray): List<Song> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val videoId = obj.optString("youtube_id", "").let { if (it == "null") "" else it }
            val rawThumb = obj.optString("thumbnail_url").takeIf { it.isNotBlank() && it != "null" }
            val noMusic = obj.optBoolean("no_music", false)
            val rawPublished = obj.optBoolean("published", false)
            val rawSource = obj.optString("source").takeIf { it.isNotBlank() && it != "null" }
            val rawTrackUrl = obj.optString("track_url").takeIf { it.isNotBlank() && it != "null" }
            val mediaType = SongMediaType.fromRaw(
                raw = obj.optString("media_type").takeIf { it != "null" },
                sourceRaw = rawSource,
            )
            val audioUrl = obj.optString("audio_url").takeIf { it.isNotBlank() && it != "null" }
            val audioStoragePath = obj.optString("audio_storage_path").takeIf { it.isNotBlank() && it != "null" }
            val lyrics = obj.optString("lyrics").takeIf { it.isNotBlank() && it != "null" }
            val syncedLyrics = if (obj.has("synced_lyrics") && !obj.isNull("synced_lyrics")) {
                when (val rawSynced = obj.opt("synced_lyrics")) {
                    is JSONArray -> rawSynced.toString()
                    is String -> rawSynced.takeIf { it.isNotBlank() && it != "null" }
                    else -> null
                }
            } else {
                null
            }
            add(
                Song(
                    id = obj.optString("id", "song-$i"),
                    categoryId = obj.optString("category_id").takeIf { it.isNotBlank() && it != "null" },
                    title = obj.optString("title", ""),
                    youtubeId = videoId,
                    thumbnailUrl = rawThumb ?: if (mediaType == SongMediaType.YOUTUBE && videoId.isNotBlank()) YouTubeHelper.defaultThumbnailUrl(videoId) else null,
                    keywords = obj.optString("keywords").takeIf { it.isNotBlank() && it != "null" },
                    sourcePermission = obj.optString("source_permission").takeIf { it.isNotBlank() && it != "null" },
                    noMusic = noMusic,
                    published = rawPublished && noMusic,
                    featured = obj.optBoolean("featured", false),
                    sortOrder = obj.optInt("sort_order", 0),
                    createdAt = obj.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
                    playCount = obj.optInt("play_count", 0),
                    mediaType = mediaType,
                    audioUrl = audioUrl,
                    audioStoragePath = audioStoragePath,
                    lyrics = lyrics,
                    syncedLyrics = syncedLyrics,
                    source = rawSource ?: mediaType.rawValue,
                    trackUrl = rawTrackUrl,
                )
            )
        }
    }

    private fun parseAnnouncements(arr: JSONArray): List<AppAnnouncement> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                AppAnnouncement(
                    id = obj.optString("id", "ann-$i"),
                    title = obj.optString("title", ""),
                    message = obj.optString("message", ""),
                    expiresAt = obj.optString("expires_at", ""),
                    active = obj.optBoolean("active", true),
                    createdAt = obj.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
                )
            )
        }
    }
}
