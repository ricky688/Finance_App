package com.example.vibefinance.util

/**
 * Capability gate for recent bank app auto-selection on transfers.
 * Disabled in the Google Play flavor to avoid declaring PACKAGE_USAGE_STATS.
 */
object RecentBankAppSupport {
    const val isSupported: Boolean = false
}
