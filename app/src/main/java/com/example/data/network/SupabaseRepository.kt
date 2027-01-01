package com.example.data.network

import com.example.BuildConfig
import com.example.data.model.AdminSession
import com.example.data.model.Category
import com.example.data.model.ReportItem
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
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

    suspend fun fetchCategories(): Result<List<Category>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/categories?select=id,name,color,sort_order&order=sort_order.asc")
            .supabaseHeaders()
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("خطأ في جلب الأقسام (${response.code})")
                }
                parseCategories(JSONArray(body))
            }
        }
    }

    suspend fun fetchPublishedSongs(): Result<List<Song>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at&published=eq.true&order=sort_order.asc,created_at.desc")
            .supabaseHeaders()
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("خطأ في جلب الأناشيد (${response.code})")
                }
                parseSongs(JSONArray(body))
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
                val (token, userId, userEmail) = client.newCall(authRequest).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("بيانات الدخول غير صحيحة أو الحساب غير مفعّل")
                    }
                    val json = JSONObject(body)
                    val accessToken = json.getString("access_token")
                    val userObj = json.getJSONObject("user")
                    Triple(
                        accessToken,
                        userObj.getString("id"),
                        userObj.optString("email", email.trim()),
                    )
                }

                // Verify user exists in public.admins (enforced by RLS policy "own admin row")
                val adminCheck = Request.Builder()
                    .url("$baseUrl/rest/v1/admins?select=user_id&user_id=eq.$userId")
                    .supabaseHeaders(token)
                    .get()
                    .build()

                client.newCall(adminCheck).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("فشل التحقق من صلاحية المشرف")
                    }
                    val arr = JSONArray(body)
                    if (arr.length() == 0) {
                        throw IllegalStateException("هذا الحساب غير مسجل في جدول المشرفين (admins)")
                    }
                }

                AdminSession(accessToken = token, userId = userId, email = userEmail)
            }
        }

    suspend fun fetchAllSongsAdmin(accessToken: String): Result<List<Song>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/songs?select=id,category_id,title,youtube_id,thumbnail_url,keywords,source_permission,no_music,published,featured,sort_order,created_at&order=sort_order.asc,created_at.desc")
                .supabaseHeaders(accessToken)
                .get()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("خطأ في جلب أناشيد لوحة التحكم (${response.code})")
                    }
                    parseSongs(JSONArray(body))
                }
            }
        }

    suspend fun upsertSongAdmin(accessToken: String, song: Song, isNew: Boolean): Result<Song> =
        withContext(Dispatchers.IO) {
            if (song.published && !song.noMusic) {
                return@withContext Result.failure(
                    IllegalArgumentException("لا يمكن نشر النشيد قبل تأكيد خلوه من الموسيقى")
                )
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

            val json = JSONObject().apply {
                if (song.categoryId.isNullOrBlank()) {
                    put("category_id", JSONObject.NULL)
                } else {
                    put("category_id", song.categoryId)
                }
                put("title", song.title.trim())
                put("youtube_id", song.youtubeId.trim())
                put("thumbnail_url", song.thumbnailUrl?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("keywords", song.keywords?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("source_permission", song.sourcePermission?.trim().takeIf { !it.isNullOrBlank() } ?: JSONObject.NULL)
                put("no_music", song.noMusic)
                put("published", song.published)
                put("featured", song.featured)
                put("sort_order", song.sortOrder)
            }

            val request = if (isNew) {
                Request.Builder()
                    .url("$baseUrl/rest/v1/songs")
                    .supabaseHeaders(accessToken)
                    .header("Prefer", "return=representation")
                    .post(json.toString().toRequestBody(jsonMediaType))
                    .build()
            } else {
                Request.Builder()
                    .url("$baseUrl/rest/v1/songs?id=eq.${song.id}")
                    .supabaseHeaders(accessToken)
                    .header("Prefer", "return=representation")
                    .patch(json.toString().toRequestBody(jsonMediaType))
                    .build()
            }

            runCatching {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حفظ النشيد (${response.code})")
                    }
                    val arr = JSONArray(body)
                    if (arr.length() > 0) parseSongs(arr).first() else song
                }
            }
        }

    suspend fun deleteSongAdmin(accessToken: String, songId: String): Result<Unit> =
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
            }
        }

    suspend fun upsertCategoryAdmin(
        accessToken: String,
        category: Category,
        isNew: Boolean,
    ): Result<Category> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
        val json = JSONObject().apply {
            put("name", category.name.trim())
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
            Request.Builder()
                .url("$baseUrl/rest/v1/categories?id=eq.${category.id}")
                .supabaseHeaders(accessToken)
                .header("Prefer", "return=representation")
                .patch(json.toString().toRequestBody(jsonMediaType))
                .build()
        }

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("تعذر حفظ القسم (${response.code})")
                }
                val arr = JSONArray(body)
                if (arr.length() > 0) parseCategories(arr).first() else category
            }
        }
    }

    suspend fun deleteCategoryAdmin(accessToken: String, categoryId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase غير مهيأ"))
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/categories?id=eq.$categoryId")
                .supabaseHeaders(accessToken)
                .delete()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("تعذر حذف القسم (${response.code})")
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

    private fun parseCategories(arr: JSONArray): List<Category> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                Category(
                    id = obj.getString("id"),
                    name = obj.optString("name", ""),
                    color = obj.optString("color").takeIf { it.isNotBlank() && it != "null" },
                    sortOrder = obj.optInt("sort_order", 0),
                )
            )
        }
    }

    private fun parseSongs(arr: JSONArray): List<Song> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val videoId = obj.optString("youtube_id", "")
            val rawThumb = obj.optString("thumbnail_url").takeIf { it.isNotBlank() && it != "null" }
            add(
                Song(
                    id = obj.getString("id"),
                    categoryId = obj.optString("category_id").takeIf { it.isNotBlank() && it != "null" },
                    title = obj.optString("title", ""),
                    youtubeId = videoId,
                    thumbnailUrl = rawThumb ?: if (videoId.isNotBlank()) YouTubeHelper.defaultThumbnailUrl(videoId) else null,
                    keywords = obj.optString("keywords").takeIf { it.isNotBlank() && it != "null" },
                    sourcePermission = obj.optString("source_permission").takeIf { it.isNotBlank() && it != "null" },
                    noMusic = obj.optBoolean("no_music", false),
                    published = obj.optBoolean("published", false),
                    featured = obj.optBoolean("featured", false),
                    sortOrder = obj.optInt("sort_order", 0),
                    createdAt = obj.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
                )
            )
        }
    }
}
