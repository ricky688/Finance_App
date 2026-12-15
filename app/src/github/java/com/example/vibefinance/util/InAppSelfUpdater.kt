package com.example.vibefinance.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

internal sealed interface SelfUpdateState {
    data object Idle : SelfUpdateState
    data class Downloading(val progress: Float) : SelfUpdateState
    data object Verifying : SelfUpdateState
    data object PermissionRequired : SelfUpdateState
    data object InstallerLaunched : SelfUpdateState
    data class Failed(val reason: String) : SelfUpdateState
}

/**
 * GitHub-flavor in-app self-updater (similar to Morphe Manager / Obtainium):
 * 1. Downloads the signed release APK over HTTPS into app cache with live progress.
 * 2. Verifies packageName, versionCode, and matching signing certificate SHA-256 against the installed app.
 * 3. Prompts for "Install unknown apps" permission if needed, then launches the system installer via FileProvider.
 */
internal object InAppSelfUpdater {
    const val isSupported: Boolean = true
    private const val UPDATES_DIR = "updates"
    private const val APK_FILENAME = "VibeFinance-update.apk"
    private const val MAX_APK_BYTES = 200L * 1024L * 1024L
    private const val MAX_REDIRECTS = 5

    private val allowedHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: Uri,
        expectedVersionCode: Long,
        onState: (SelfUpdateState) -> Unit,
    ) {
        val appContext = context.applicationContext
        val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val targetFile = File(updatesDir, APK_FILENAME)
        val tempFile = File(updatesDir, "$APK_FILENAME.part")

        try {
            // Reuse already-downloaded & verified APK if the user is returning after granting install permission.
            val reusable = targetFile.exists() && withContext(Dispatchers.IO) {
                verifyDownloadedApk(appContext, targetFile, expectedVersionCode)
            }
            if (!reusable) {
                onState(SelfUpdateState.Downloading(0f))
                withContext(Dispatchers.IO) {
                    downloadHttpsApk(downloadUrl.toString(), tempFile) { progress ->
                        onState(SelfUpdateState.Downloading(progress))
                    }
                    onState(SelfUpdateState.Verifying)
                    if (!verifyDownloadedApk(appContext, tempFile, expectedVersionCode)) {
                        tempFile.delete()
                        throw IOException("APK signature or version verification failed")
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !appContext.packageManager.canRequestPackageInstalls()
            ) {
                onState(SelfUpdateState.PermissionRequired)
                return
            }

            val apkUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                targetFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(installIntent)
            }
            onState(SelfUpdateState.InstallerLaunched)
        } catch (cancelled: CancellationException) {
            tempFile.delete()
            throw cancelled
        } catch (error: Exception) {
            tempFile.delete()
            onState(SelfUpdateState.Failed(error.localizedMessage ?: "Update failed"))
        }
    }

    fun openInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun clearCachedUpdate(context: Context) {
        runCatching {
            File(File(context.applicationContext.cacheDir, UPDATES_DIR), APK_FILENAME).delete()
        }
    }

    private suspend fun downloadHttpsApk(
        initialUrl: String,
        destFile: File,
        onProgress: (Float) -> Unit,
    ) {
        var currentUrl = initialUrl
        var redirects = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val url = URL(currentUrl)
            if (!url.protocol.equals("https", ignoreCase = true) ||
                url.host.lowercase() !in allowedHosts
            ) {
                throw IOException("Disallowed update host: ${url.host}")
            }
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "VibeFinance-Updater/1.0 (Android)")
                setRequestProperty("Accept", "application/octet-stream")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IOException("Redirect without Location")
                    redirects++
                    if (redirects > MAX_REDIRECTS) throw IOException("Too many redirects")
                    currentUrl = URL(url, location).toString()
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IOException("HTTP $code")
                }
                val totalBytes = conn.contentLengthLong.coerceAtMost(MAX_APK_BYTES)
                var downloaded = 0L
                var lastReported = -1f
                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) throw IOException("APK exceeds size limit")
                            output.write(buffer, 0, read)
                            if (totalBytes > 0L) {
                                val pct = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                if (pct - lastReported >= 0.01f || pct >= 1f) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                onProgress(1f)
                return
            } finally {
                conn.disconnect()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedVersionCode: Long,
    ): Boolean {
        if (!apkFile.exists() || apkFile.length() <= 0L) return false
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } ?: return false

        if (archiveInfo.packageName != context.packageName) return false
        val archiveCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        if (archiveCode < expectedVersionCode) return false

        val installedInfo = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(context.packageName, flags)
        }
        val installedDigests = extractCertSha256Set(installedInfo)
        val archiveDigests = extractCertSha256Set(archiveInfo)
        return installedDigests.isNotEmpty() && installedDigests == archiveDigests
    }

    @Suppress("DEPRECATION")
    private fun extractCertSha256Set(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            info.signatures
        } ?: return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
