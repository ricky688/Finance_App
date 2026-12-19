package com.example.vibefinance.util

/**
 * Capability gate for recent bank app auto-selection on transfers.
 * Enabled in the GitHub flavor where PACKAGE_USAGE_STATS is declared.
 */
object RecentBankAppSupport {
    const val isSupported: Boolean = true
}
