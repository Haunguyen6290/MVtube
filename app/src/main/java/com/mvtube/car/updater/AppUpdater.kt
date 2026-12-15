package com.mvtube.car.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mvtube.car.BuildConfig
import com.mvtube.car.data.extractor.OkHttpDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

object AppUpdater {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Haunguyen6290/MVtube/releases/latest"

    suspend fun checkForUpdate(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MVtube-Car/${BuildConfig.VERSION_NAME}")
                .build()

            OkHttpDownloader.sharedOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Không kiểm tra được cập nhật (HTTP ${response.code})")
                }
                val body = response.body?.string() ?: error("Phản hồi trống từ máy chủ")
                val json = JSONObject(body)

                val tagName = json.optString("tag_name").trim()
                val remoteVersion = tagName.removePrefix("v").removePrefix("V")
                if (!isNewerVersion(remoteVersion, BuildConfig.VERSION_NAME)) {
                    return@runCatching null
                }

                val assets = json.optJSONArray("assets") ?: return@runCatching null
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }

                if (apkUrl.isNullOrBlank() || !isTrustedDownloadUrl(apkUrl)) {
                    return@runCatching null
                }

                UpdateInfo(
                    versionName = remoteVersion,
                    releaseNotes = json.optString("body").trim(),
                    downloadUrl = apkUrl
                )
            }
        }
    }

    internal fun isTrustedDownloadUrl(url: String): Boolean {
        return url.startsWith("https://github.com/Haunguyen6290/MVtube/") ||
            url.startsWith("https://objects.githubusercontent.com/")
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(isTrustedDownloadUrl(downloadUrl)) { "Nguồn tải bản cập nhật không hợp lệ" }
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "MVtube-update.apk")
            if (apkFile.exists()) apkFile.delete()

            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "MVtube-Car/${BuildConfig.VERSION_NAME}")
                .build()

            OkHttpDownloader.sharedOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Không tải được bản cập nhật (HTTP ${response.code})")
                }
                val body = response.body ?: error("Dữ liệu tải về trống")
                val totalBytes = body.contentLength()
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val percent = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                                onProgress(percent)
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(100)
            apkFile
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(installIntent) }.isSuccess
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        val cParts = current.split(".").mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        if (rParts.isEmpty() || cParts.isEmpty()) return false
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}
