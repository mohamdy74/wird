package com.wird.quran.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.wird.quran.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class Available(val info: AppUpdateInfo) : UpdateUiState()
    data class Downloading(
        val info: AppUpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState() {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState()
    data class Error(val info: AppUpdateInfo?, val messageAr: String) : UpdateUiState()
    data object UpToDate : UpdateUiState()
}

/**
 * Self-contained, zero-SDK, in-app APK updater backed by GitHub Releases API.
 * Downloads the APK directly into cache/updates/ with progress and launches the native
 * Android package installer via FileProvider — never redirects the user to a browser.
 */
object AppUpdater {
    private val json = Json { ignoreUnknownKeys = true }
    private val APK_ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    fun compareVersions(remote: String, current: String): Int {
        val rParts = remote.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    suspend fun checkForUpdate(
        githubRepo: String = BuildConfig.GITHUB_RELEASES_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = githubRepo.trim().trim('/')
            if (cleanRepo.isBlank() || !cleanRepo.contains('/')) {
                return@runCatching null
            }
            val apiUrl = "https://api.github.com/repos/$cleanRepo/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            val bodyText = try {
                val code = conn.responseCode
                if (code !in 200..299) return@runCatching null
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val root = json.parseToJsonElement(bodyText).jsonObject
            val tagName = root["tag_name"]?.jsonPrimitive?.content ?: return@runCatching null
            if (compareVersions(tagName, currentVersion) <= 0) {
                return@runCatching null
            }

            val notes = root["body"]?.jsonPrimitive?.content.orEmpty().trim()
            val assets = root["assets"]?.jsonArray ?: return@runCatching null
            val apkAsset = assets
                .map { it.jsonObject }
                .firstOrNull {
                    it["name"]?.jsonPrimitive?.content?.endsWith(".apk", ignoreCase = true) == true
                } ?: return@runCatching null

            val apkUrl = apkAsset["browser_download_url"]?.jsonPrimitive?.content ?: return@runCatching null
            val sizeBytes = apkAsset["size"]?.jsonPrimitive?.longOrNull ?: 0L

            AppUpdateInfo(
                versionName = tagName.removePrefix("v").removePrefix("V"),
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = sizeBytes
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, "wird-${info.versionName}.apk")
            val part = File(updatesDir, "wird-${info.versionName}.apk.part")

            // Remove stale cached APKs
            updatesDir.listFiles()?.forEach { f ->
                if (f != target && f != part) f.delete()
            }

            val conn = (URL(info.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 60_000
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                val total = if (conn.contentLengthLong > 0L) conn.contentLengthLong else info.apkSizeBytes
                var downloaded = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(part, false).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            output.write(buf, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            if (!isValidApkFile(part)) {
                part.delete()
                error("Downloaded APK file is invalid or incomplete")
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target
        }
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 100_000L) return false
        return runCatching {
            val magic = ByteArray(4)
            val read = FileInputStream(file).use { it.read(magic) }
            read == 4 && magic.contentEquals(APK_ZIP_MAGIC)
        }.getOrDefault(false)
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchInAppInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
