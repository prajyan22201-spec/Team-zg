package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

const val DEFAULT_UPDATE_APK_URL =
    "https://github.com/prajyan22201-spec/Team-zg/releases/latest/download/app-debug.apk"
private const val GITHUB_LATEST_RELEASE_API =
    "https://api.github.com/repos/prajyan22201-spec/Team-zg/releases/latest"

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val fileSizeBytes: Long = 0L,
    val forceUpdate: Boolean = false,
    val source: String = "App Config",
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: AppUpdateInfo) : UpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateUiState {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState
    data class NeedsInstallPermission(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateUiState
}

object AppUpdateManager {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun isSafeHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length <= 500
    }

    fun currentVersionCode(): Long = BuildConfig.VERSION_CODE.toLong()
    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    /**
     * Checks both Firestore AppConfig and GitHub Releases API for a newer APK build.
     * Picks the highest versionCode available above the installed version.
     */
    suspend fun checkForUpdate(appConfig: AppConfig): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val currentCode = currentVersionCode()

        // 1. Check Admin-configured Firestore update metadata (instant push to all users)
        val configUrl = appConfig.updateApkUrl.trim().ifBlank { DEFAULT_UPDATE_APK_URL }
        val configCandidate = if (
            appConfig.latestVersionCode > currentCode &&
            isSafeHttpsUrl(configUrl)
        ) {
            AppUpdateInfo(
                versionCode = appConfig.latestVersionCode,
                versionName = appConfig.latestVersionName.trim().ifBlank { "Build ${appConfig.latestVersionCode}" },
                apkUrl = configUrl,
                releaseNotes = appConfig.updateNotes.trim()
                    .ifBlank { "A newer version of Team ZG Play is ready to install." },
                forceUpdate = appConfig.forceUpdate,
                source = "Team ZG Play",
            )
        } else null

        // 2. Check GitHub Releases API automatically (no Admin edit needed after a GitHub build)
        val githubCandidate = fetchGithubLatestRelease()?.takeIf { it.versionCode > currentCode }

        when {
            configCandidate != null && githubCandidate != null -> {
                if (configCandidate.versionCode >= githubCandidate.versionCode) {
                    configCandidate.copy(
                        fileSizeBytes = if (configCandidate.apkUrl == githubCandidate.apkUrl) {
                            githubCandidate.fileSizeBytes
                        } else 0L
                    )
                } else {
                    githubCandidate.copy(forceUpdate = configCandidate.forceUpdate)
                }
            }
            configCandidate != null -> configCandidate
            else -> githubCandidate
        }
    }

    private fun fetchGithubLatestRelease(): AppUpdateInfo? {
        return try {
            val request = Request.Builder()
                .url(GITHUB_LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TeamZGPlay/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                val json = JSONObject(raw)
                val body = json.optString("body", "")
                val title = json.optString("name", json.optString("tag_name", "Latest Update"))

                val assets = json.optJSONArray("assets") ?: return null
                var apkUrl = ""
                var apkSize = 0L
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val dlUrl = asset.optString("browser_download_url", "")
                        if (isSafeHttpsUrl(dlUrl)) {
                            apkUrl = dlUrl
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }
                if (apkUrl.isBlank()) return null

                // Parse "- App version: 1.2 (code 3)" inserted by build-apk.yml
                val versionMatch = Regex(
                    """App version:\s*([^\s(]+)\s*\(code\s*(\d+)\)""",
                    RegexOption.IGNORE_CASE,
                ).find(body)

                val parsedCode = versionMatch?.groupValues?.getOrNull(2)?.toLongOrNull() ?: return null
                val parsedName = versionMatch.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: title

                val cleanNotes = body
                    .lines()
                    .filterNot {
                        it.contains("GitHub Actions run", ignoreCase = true) ||
                            it.contains("Source commit SHA", ignoreCase = true) ||
                            it.contains("APK SHA-", ignoreCase = true) ||
                            it.contains("temporary debug keystore", ignoreCase = true) ||
                            it.contains("Play Store production", ignoreCase = true)
                    }
                    .joinToString("\n")
                    .trim()
                    .ifBlank { "New features, improvements, and bug fixes for Team ZG Play." }

                AppUpdateInfo(
                    versionCode = parsedCode,
                    versionName = parsedName,
                    apkUrl = apkUrl,
                    releaseNotes = cleanNotes,
                    fileSizeBytes = apkSize,
                    forceUpdate = false,
                    source = "GitHub Release",
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Streams the APK directly into app cacheDir/updates/ (zero broad storage permissions).
     */
    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isSafeHttpsUrl(info.apkUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Update URL must use HTTPS."))
        }
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "team-zg-update.apk.part")
            val finalFile = File(updatesDir, "team-zg-update.apk")
            if (tempFile.exists()) tempFile.delete()

            val request = Request.Builder()
                .url(info.apkUrl)
                .header("User-Agent", "TeamZGPlay/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code}).")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Empty update response."))
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.fileSizeBytes

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReportMs = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 80L) {
                                lastReportMs = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                        onProgress(downloaded, totalBytes)
                    }
                }
            }

            if (!tempFile.exists() || tempFile.length() < 100_000L) {
                tempFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Downloaded APK file appears incomplete.")
                )
            }
            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(finalFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openInBrowser(context: Context, url: String) {
        if (!isSafeHttpsUrl(url)) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
