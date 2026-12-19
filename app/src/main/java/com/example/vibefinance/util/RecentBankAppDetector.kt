package com.example.vibefinance.util

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import java.util.Locale

data class TransferAutoSelection(
    val sourceAccountId: Long?,
    val destinationAccountId: Long?,
    val matchedAccountNames: List<String>,
)

/**
 * Detects recently foregrounded bank apps via [UsageStatsManager] and maps them
 * strictly to accounts where the user explicitly configured [AccountEntity.linkedAppPackage].
 */
object RecentBankAppDetector {

    private const val PREFS_NAME = "vibe_finance_prefs"
    private const val KEY_ENABLED = "transfer_recent_bank_auto_select"
    const val DEFAULT_WINDOW_MS = 15L * 60L * 1000L

    fun isEnabled(context: Context): Boolean {
        if (!RecentBankAppSupport.isSupported) return false
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        if (!RecentBankAppSupport.isSupported) return false
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val packageIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(packageIntent) }
            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
    }

    fun queryRecentForegroundPackages(
        context: Context,
        windowMs: Long = DEFAULT_WINDOW_MS,
        nowMs: Long = System.currentTimeMillis(),
    ): List<String> {
        if (!hasUsageStatsPermission(context)) return emptyList()
        val usageStats = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val startMs = (nowMs - windowMs).coerceAtLeast(0L)
        val events = runCatching { usageStats.queryEvents(startMs, nowMs) }.getOrNull()
            ?: return emptyList()

        val lastSeenByPackage = LinkedHashMap<String, Long>()
        val event = UsageEvents.Event()
        val selfPkg = context.packageName
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForeground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (!isForeground) continue
            val pkg = event.packageName?.trim().orEmpty()
            if (pkg.isEmpty() || pkg == selfPkg) continue
            val prev = lastSeenByPackage[pkg]
            if (prev == null || event.timeStamp > prev) {
                lastSeenByPackage[pkg] = event.timeStamp
            }
        }
        return lastSeenByPackage.entries
            .sortedByDescending { it.value }
            .map { it.key }
    }

    /**
     * Resolves transfer source/destination accounts from [recentPackages] (ordered most-recent first).
     * Strictly matches accounts where [AccountEntity.linkedAppPackage] was explicitly configured.
     */
    fun resolveTransferAccounts(
        recentPackages: List<String>,
        accounts: List<AccountEntity>,
        accountFrequency: Map<Long, Int> = emptyMap(),
        prefilledDestinationAccountId: Long? = null,
    ): TransferAutoSelection? {
        if (recentPackages.isEmpty() || accounts.isEmpty()) return null

        val accountsByPackage = accounts
            .mapNotNull { account ->
                val pkg = normalizeLinkedPackage(account.linkedAppPackage) ?: return@mapNotNull null
                pkg to account
            }
            .groupBy({ it.first }, { it.second })

        if (accountsByPackage.isEmpty()) return null

        val seenPackages = LinkedHashSet<String>()
        val matchedAccounts = mutableListOf<AccountEntity>()
        for (rawPkg in recentPackages) {
            val normalized = rawPkg.trim().lowercase(Locale.ROOT)
            if (normalized.isEmpty() || !seenPackages.add(normalized)) continue
            val candidates = accountsByPackage[normalized] ?: continue
            val best = pickPreferredAccount(candidates, accountFrequency, excludeId = null) ?: continue
            matchedAccounts += best
            if (matchedAccounts.size >= 2) break
        }

        if (matchedAccounts.isEmpty()) return null

        if (prefilledDestinationAccountId != null) {
            val source = matchedAccounts.firstOrNull { it.id != prefilledDestinationAccountId }
                ?: recentPackages.asSequence()
                    .map { it.trim().lowercase(Locale.ROOT) }
                    .distinct()
                    .mapNotNull { pkg ->
                        accountsByPackage[pkg]?.let {
                            pickPreferredAccount(it, accountFrequency, excludeId = prefilledDestinationAccountId)
                        }
                    }
                    .firstOrNull()
                ?: return null
            return TransferAutoSelection(
                sourceAccountId = source.id,
                destinationAccountId = prefilledDestinationAccountId,
                matchedAccountNames = listOf(source.name),
            )
        }

        return if (matchedAccounts.size == 1) {
            val source = matchedAccounts[0]
            TransferAutoSelection(
                sourceAccountId = source.id,
                destinationAccountId = null,
                matchedAccountNames = listOf(source.name),
            )
        } else {
            // Earlier foregrounded bank app -> transfer source; most recently foregrounded -> destination.
            val destination = matchedAccounts[0]
            val source = matchedAccounts[1]
            TransferAutoSelection(
                sourceAccountId = source.id,
                destinationAccountId = destination.id,
                matchedAccountNames = listOf(source.name, destination.name),
            )
        }
    }

    internal fun normalizeLinkedPackage(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("none", ignoreCase = true)) return null
        return trimmed.lowercase(Locale.ROOT)
    }

    private fun pickPreferredAccount(
        candidates: List<AccountEntity>,
        accountFrequency: Map<Long, Int>,
        excludeId: Long?,
    ): AccountEntity? = candidates
        .asSequence()
        .filter { excludeId == null || it.id != excludeId }
        .sortedWith(
            compareBy<AccountEntity> { accountTypePriority(it.type) }
                .thenByDescending { accountFrequency[it.id] ?: 0 }
                .thenByDescending { it.balance }
                .thenBy { it.id }
        )
        .firstOrNull()

    private fun accountTypePriority(type: AccountType): Int = when (type) {
        AccountType.BANK -> 0
        AccountType.DEBIT -> 1
        AccountType.CASH -> 2
        AccountType.CC -> 3
        AccountType.INVESTMENT -> 4
    }
}
