package com.rahul.auraplay.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val latestVersionName: String,
    val tagName: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val releasePageUrl: String,
    val releaseNotes: String,
    val isUpdateAvailable: Boolean
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class Success(val info: ReleaseUpdateInfo) : UpdateCheckResult
    data class Downloading(val info: ReleaseUpdateInfo, val progressPercent: Int) : UpdateCheckResult
    data class ReadyToInstall(val info: ReleaseUpdateInfo, val apkFile: File) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {

    private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    suspend fun checkLatestRelease(
        githubRepo: String,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanRepo = githubRepo.trim().removePrefix("https://github.com/").removeSuffix("/")
        if (!REPO_PATTERN.matches(cleanRepo)) {
            return@withContext UpdateCheckResult.Error(
                "Enter your GitHub repository in owner/repo format (e.g. debnathrahul18182112-lab/AURA-PLAY-RELEASE)."
            )
        }

        val apiUrl = "https://api.github.com/repos/$cleanRepo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "AuraPlay-Android/$currentVersionName")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.Error(
                    "No GitHub Releases published yet for $cleanRepo."
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Could not reach GitHub Releases (HTTP $code)."
                )
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val latestVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { "1.1.0" }
            val releasePageUrl = json.optString("html_url", "").trim()
            val releaseNotes = json.optString("body", "").trim()

            var versionedApkUrl = ""
            var versionedApkName = ""
            var fallbackApkUrl = ""
            var fallbackApkName = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && isTrustedGithubHttpsUrl(downloadUrl)) {
                        val isLatestAlias = name.equals("AuraPlay-latest.apk", ignoreCase = true) ||
                            name.endsWith("-latest.apk", ignoreCase = true)
                        if (!isLatestAlias) {
                            // Prefer the explicitly versioned APK (e.g. AuraPlay-v1.2.0.apk)
                            if (versionedApkUrl.isBlank() || name.contains(latestVersion, ignoreCase = true)) {
                                versionedApkUrl = downloadUrl
                                versionedApkName = name
                            }
                        } else if (fallbackApkUrl.isBlank()) {
                            fallbackApkUrl = downloadUrl
                            fallbackApkName = name
                        }
                    }
                }
            }

            val apkUrl = versionedApkUrl.ifBlank { fallbackApkUrl }
            val apkName = versionedApkName.ifBlank { fallbackApkName }.ifBlank { "AuraPlay-$tagName.apk" }

            val safeReleasePage = if (isTrustedGithubHttpsUrl(releasePageUrl)) {
                releasePageUrl
            } else {
                "https://github.com/$cleanRepo/releases/latest"
            }

            val finalDownloadUrl = apkUrl.ifBlank { safeReleasePage }
            val updateAvailable = compareSemanticVersions(latestVersion, currentVersionName) > 0

            UpdateCheckResult.Success(
                ReleaseUpdateInfo(
                    latestVersionName = latestVersion,
                    tagName = tagName.ifBlank { "v$latestVersion" },
                    apkDownloadUrl = finalDownloadUrl,
                    apkFileName = apkName,
                    releasePageUrl = safeReleasePage,
                    releaseNotes = releaseNotes,
                    isUpdateAvailable = updateAvailable
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error("Update check failed: ${e.localizedMessage ?: "Check internet connection."}")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(isTrustedGithubHttpsUrl(downloadUrl)) {
                "Blocked untrusted download URL."
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "auraplay-update.apk")
            val baseCanonical = updatesDir.canonicalPath + File.separator
            require(targetFile.canonicalPath.startsWith(baseCanonical)) {
                "Invalid update file destination."
            }

            // Follow GitHub asset redirects manually while verifying every hop stays on trusted HTTPS hosts
            var currentUrl = downloadUrl
            var connection: HttpURLConnection? = null
            var hops = 0
            try {
                while (hops < 5) {
                    require(isTrustedGithubHttpsUrl(currentUrl)) {
                        "Blocked redirect to untrusted host."
                    }
                    connection?.disconnect()
                    connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "AuraPlay-Android")
                    }
                    val status = connection.responseCode
                    if (status in listOf(301, 302, 303, 307, 308)) {
                        val nextLoc = connection.getHeaderField("Location")
                            ?: error("Redirect missing Location header.")
                        currentUrl = nextLoc
                        hops++
                    } else if (status in 200..299) {
                        break
                    } else {
                        error("APK download failed (HTTP $status).")
                    }
                }

                val activeConn = connection ?: error("Unable to connect.")
                val totalBytes = activeConn.contentLengthLong
                var downloaded = 0L
                var lastPct = -1

                activeConn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                onProgress(100)
                targetFile
            } finally {
                connection?.disconnect()
            }
        }
    }

    /**
     * Launches Android's system package installer for the downloaded APK via FileProvider.
     * Returns true if the installer opened, or false if the user needs to grant Install Unknown Apps first.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(permIntent) }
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
        context.startActivity(installIntent)
        return true
    }

    fun isTrustedGithubHttpsUrl(urlString: String): Boolean {
        if (urlString.isBlank()) return false
        val uri = runCatching { Uri.parse(urlString) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS
    }

    fun compareSemanticVersions(remote: String, local: String): Int {
        val remoteParts = remote.removePrefix("v").removePrefix("V")
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
        val localParts = local.removePrefix("v").removePrefix("V")
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
