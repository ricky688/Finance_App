package com.example.vibefinance.util

import android.net.Uri
import android.util.Log
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

internal enum class AppUpdateChannel { PLAY, GITHUB, UNKNOWN }

internal fun appUpdateChannel(installer: String?, githubDistribution: Boolean): AppUpdateChannel = when {
    installer == "com.android.vending" -> AppUpdateChannel.PLAY
    githubDistribution -> AppUpdateChannel.GITHUB
    else -> AppUpdateChannel.UNKNOWN
}

internal sealed interface GitHubUpdateResult {
    data class Available(
        val version: String,
        val notes: String,
        val page: Uri,
        val versionCode: Long = 0L,
        val downloadUrl: Uri? = null,
    ) : GitHubUpdateResult
    data class Current(
        val version: String = "",
        val notes: String = "",
        val page: Uri? = null,
    ) : GitHubUpdateResult
    data object NoStableRelease : GitHubUpdateResult
    data object InvalidRelease : GitHubUpdateResult
    data object Unavailable : GitHubUpdateResult
}

internal object GitHubUpdateChecker {
    private const val TAG = "GitHubUpdate"
    private const val REPOSITORY = "ricky688/Finance_App"
    private const val USER_AGENT = "VibeFinance/1.0 (Android)"
    private const val API_VERSION = "2022-11-28"
    private const val MAX_RESPONSE_CHARS = 512_000
    private val phoneApk = Regex("VibeFinance-([0-9]+\\.[0-9]+\\.[0-9]+)-([1-9][0-9]*)-release\\.apk")

    private fun logWarn(message: String, cause: Throwable? = null) {
        try {
            if (cause != null) Log.w(TAG, message, cause) else Log.w(TAG, message)
        } catch (_: RuntimeException) {
            // Pure JVM unit tests without android.util.Log mock
        }
    }

    suspend fun check(installedCode: Long): GitHubUpdateResult = withContext(Dispatchers.IO) {
        try {
            val connection = URL("https://api.github.com/repos/$REPOSITORY/releases/latest")
                .openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("X-GitHub-Api-Version", API_VERSION)
                when (val statusCode = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        val body = StringBuilder()
                        val buffer = CharArray(8192)
                        var count = reader.read(buffer)
                        while (count != -1) {
                            if (body.length + count > MAX_RESPONSE_CHARS) {
                                logWarn("GitHub release response exceeded $MAX_RESPONSE_CHARS chars")
                                return@use GitHubUpdateResult.InvalidRelease
                            }
                            body.append(buffer, 0, count)
                            count = reader.read(buffer)
                        }
                        interpret(body.toString(), installedCode)
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        logWarn("GitHub latest release returned HTTP 404")
                        GitHubUpdateResult.NoStableRelease
                    }
                    else -> {
                        logWarn("GitHub latest release returned HTTP $statusCode")
                        GitHubUpdateResult.Unavailable
                    }
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            logWarn("GitHub update check failed with IOException: ${e.message}", e)
            GitHubUpdateResult.Unavailable
        }
    }

    internal fun interpret(body: String, installedCode: Long): GitHubUpdateResult = try {
        interpretRelease(JSONObject(body), installedCode)
    } catch (e: JSONException) {
        logWarn("GitHub release JSON parse failed: ${e.message}", e)
        GitHubUpdateResult.InvalidRelease
    }

    private fun interpretRelease(release: JSONObject, installedCode: Long): GitHubUpdateResult {
        val draft = release.getBoolean("draft")
        val prerelease = release.getBoolean("prerelease")
        if (draft || prerelease) return GitHubUpdateResult.NoStableRelease

        val assets = release.getJSONArray("assets")
        val matchedPair = (0 until assets.length()).mapNotNull { index ->
            val assetObj = assets.getJSONObject(index)
            val m = phoneApk.matchEntire(assetObj.getString("name")) ?: return@mapNotNull null
            assetObj to m
        }.singleOrNull() ?: run {
            logWarn("GitHub release did not contain a single matching VibeFinance APK asset")
            return GitHubUpdateResult.InvalidRelease
        }
        val (assetObj, match) = matchedPair
        val (version, codeText) = match.destructured
        val code = codeText.toIntOrNull() ?: run {
            logWarn("GitHub release APK asset had invalid versionCode: $codeText")
            return GitHubUpdateResult.InvalidRelease
        }
        val tag = release.getString("tag_name")
        if (tag.removePrefix("v") != version) {
            logWarn("GitHub release tag '$tag' did not match APK version '$version'")
            return GitHubUpdateResult.InvalidRelease
        }
        val page = Uri.parse("https://github.com/$REPOSITORY/releases/tag").buildUpon()
            .appendPath(tag)
            .build()
        val notes = release.optString("body").takeUnless { release.isNull("body") }.orEmpty().trim().take(16_000)
        if (code <= installedCode) {
            return GitHubUpdateResult.Current(version = version, notes = notes, page = page)
        }

        val rawDownload = assetObj.optString("browser_download_url", "").takeIf {
            it.startsWith("https://github.com/$REPOSITORY/releases/download/")
        } ?: "https://github.com/$REPOSITORY/releases/download/$tag/${assetObj.getString("name")}"
        return GitHubUpdateResult.Available(
            version = version,
            notes = notes,
            page = page,
            versionCode = code.toLong(),
            downloadUrl = Uri.parse(rawDownload),
        )
    }
}
