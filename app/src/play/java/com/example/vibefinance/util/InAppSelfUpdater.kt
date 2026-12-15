package com.example.vibefinance.util

import android.content.Context
import android.net.Uri

internal sealed interface SelfUpdateState {
    data object Idle : SelfUpdateState
    data class Downloading(val progress: Float) : SelfUpdateState
    data object Verifying : SelfUpdateState
    data object PermissionRequired : SelfUpdateState
    data object InstallerLaunched : SelfUpdateState
    data class Failed(val reason: String) : SelfUpdateState
}

/**
 * Play flavor stub: Google Play builds must not include REQUEST_INSTALL_PACKAGES or APK downloaders.
 */
internal object InAppSelfUpdater {
    const val isSupported: Boolean = false

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: Uri,
        expectedVersionCode: Long,
        onState: (SelfUpdateState) -> Unit,
    ) {
        onState(SelfUpdateState.Failed("Unsupported on Play distribution"))
    }

    fun openInstallPermissionSettings(context: Context): Boolean = false

    fun clearCachedUpdate(context: Context) = Unit
}
