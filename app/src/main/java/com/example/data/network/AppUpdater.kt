package com.example.data.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val tagName: String,
    val versionCode: Int,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val releaseNotes: String,
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data object Offline : UpdateCheckResult
    data class UpToDate(val currentVersionCode: Int, val remoteTag: String?) : UpdateCheckResult
    data class UpdateAvailable(val update: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdater {
    private val repoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val versionNumberRegex = Regex("\\d+")

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val configuredRepo: String
        get() = BuildConfig.UPDATE_REPO.trim().trim('/')

    val isConfigured: Boolean
        get() = repoRegex.matches(configuredRepo)

    fun parseTagVersionCode(tagName: String): Int? {
        val clean = tagName.trim()
        if (clean.isEmpty()) return null
        return versionNumberRegex.find(clean)?.value?.toIntOrNull()
    }

    suspend fun checkLatestRelease(networkMonitor: NetworkMonitor): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext UpdateCheckResult.NotConfigured
            }
            if (!networkMonitor.isCurrentlyOnline()) {
                return@withContext UpdateCheckResult.Offline
            }

            val url = "https://api.github.com/repos/$configuredRepo/releases/latest"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AnasheedCartoons/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            try {
                apiClient.newCall(request).execute().use { response ->
                    if (response.code == 404) {
                        return@withContext UpdateCheckResult.UpToDate(
                            currentVersionCode = BuildConfig.VERSION_CODE,
                            remoteTag = null,
                        )
                    }
                    if (response.code == 403 || response.code == 429) {
                        return@withContext UpdateCheckResult.Error("تم تجاوز حد طلبات GitHub مؤقتاً، حاول لاحقاً")
                    }
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckResult.Error("تعذر التحقق من التحديث (${response.code})")
                    }

                    val bodyStr = response.body?.string().orEmpty()
                    val json = JSONObject(bodyStr)
                    if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                        return@withContext UpdateCheckResult.UpToDate(
                            currentVersionCode = BuildConfig.VERSION_CODE,
                            remoteTag = json.optString("tag_name").takeIf { it.isNotBlank() },
                        )
                    }

                    val tagName = json.optString("tag_name").trim()
                    val remoteVersionCode = parseTagVersionCode(tagName)
                    if (remoteVersionCode == null || remoteVersionCode <= BuildConfig.VERSION_CODE) {
                        return@withContext UpdateCheckResult.UpToDate(
                            currentVersionCode = BuildConfig.VERSION_CODE,
                            remoteTag = tagName.ifBlank { null },
                        )
                    }

                    val assets = json.optJSONArray("assets")
                    var apkUrl: String? = null
                    var apkName = "update.apk"
                    var apkSize = -1L

                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name")
                            val downloadUrl = asset.optString("browser_download_url")
                            if (name.endsWith(".apk", ignoreCase = true) &&
                                downloadUrl.startsWith("https://", ignoreCase = true)
                            ) {
                                apkUrl = downloadUrl
                                apkName = name
                                apkSize = asset.optLong("size", -1L)
                                break
                            }
                        }
                    }

                    if (apkUrl == null) {
                        return@withContext UpdateCheckResult.Error("الإصدار $tagName متوفر لكن لا يوجد ملف APK مرفق")
                    }

                    val notes = json.optString("body").trim().take(600)
                    UpdateCheckResult.UpdateAvailable(
                        AppUpdateInfo(
                            tagName = tagName,
                            versionCode = remoteVersionCode,
                            apkName = apkName,
                            apkDownloadUrl = apkUrl,
                            apkSizeBytes = apkSize,
                            releaseNotes = notes,
                        ),
                    )
                }
            } catch (e: IOException) {
                if (isNetworkUnavailableException(e) || !networkMonitor.isCurrentlyOnline()) {
                    UpdateCheckResult.Offline
                } else {
                    UpdateCheckResult.Error("تعذر الاتصال بخادم التحديثات")
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message ?: "حدث خطأ غير متوقع أثناء فحص التحديث")
            }
        }

    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        networkMonitor: NetworkMonitor,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext Result.failure(IOException("لا يوجد اتصال بالإنترنت"))
        }

        val updatesDir = File(context.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
        }
        // Remove previous cached APKs to keep cache clean
        updatesDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val targetFile = File(updatesDir, "anasheed-v${update.versionCode}.apk")
        val tempFile = File(updatesDir, "anasheed-v${update.versionCode}.apk.tmp")

        val request = Request.Builder()
            .url(update.apkDownloadUrl)
            .header("User-Agent", "AnasheedCartoons/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        try {
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل تنزيل التحديث (${response.code})"),
                    )
                }

                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("ملف التحديث فارغ"))

                val totalBytes = body.contentLength().takeIf { it > 0L } ?: update.apkSizeBytes
                var downloadedBytes = 0L
                var lastReportedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            if (downloadedBytes - lastReportedBytes >= 64 * 1024 || downloadedBytes == totalBytes) {
                                lastReportedBytes = downloadedBytes
                                val fraction = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                onProgress(fraction, downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (tempFile.length() <= 0L) {
                    runCatching { tempFile.delete() }
                    return@withContext Result.failure(IllegalStateException("الملف الذي تم تنزيله غير مكتمل"))
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                onProgress(1f, targetFile.length(), targetFile.length())
                Result.success(targetFile)
            }
        } catch (e: IOException) {
            runCatching { tempFile.delete() }
            val msg = if (isNetworkUnavailableException(e) || !networkMonitor.isCurrentlyOnline()) {
                "انقطع الاتصال بالإنترنت أثناء التنزيل"
            } else {
                "تعذر تنزيل ملف التحديث"
            }
            Result.failure(IOException(msg, e))
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            Result.failure(e)
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            null
        }
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    private fun isNetworkUnavailableException(e: Throwable): Boolean {
        return e is UnknownHostException ||
            e is ConnectException ||
            e is SocketTimeoutException ||
            e is NoRouteToHostException
    }
}
