package com.rahul.auraplay.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {

    private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    suspend fun checkLatestRelease(
        githubRepo: String,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanRepo = githubRepo.trim().removePrefix("https://github.com/").removeSuffix("/")
        if (!REPO_PATTERN.matches(cleanRepo)) {
            return@withContext UpdateCheckResult.Error(
                "Enter your GitHub repository in owner/repo format (e.g. rahul/AuraPlay) to check for updates."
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
                    "No GitHub Releases published yet for $cleanRepo. Push to main to publish your first direct APK release."
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Could not reach GitHub Releases (HTTP $code). Please try again."
                )
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val latestVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { "1.0.0" }
            val releasePageUrl = json.optString("html_url", "").trim()
            val releaseNotes = json.optString("body", "").trim()

            var apkUrl = ""
            var apkName = "AuraPlay-$tagName.apk"
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && isTrustedGithubHttpsUrl(downloadUrl)) {
                        apkUrl = downloadUrl
                        apkName = name
                        break
                    }
                }
            }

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
            UpdateCheckResult.Error("Update check failed: ${e.localizedMessage ?: "Check your internet connection."}")
        } finally {
            connection?.disconnect()
        }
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
