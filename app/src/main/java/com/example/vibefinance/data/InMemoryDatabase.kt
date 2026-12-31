package com.example.vibefinance.data

import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.BudgetEntity
import com.example.vibefinance.data.entity.DiscountShop
import com.example.vibefinance.data.entity.InterceptableApp
import com.example.vibefinance.data.entity.RolloverMode
import com.example.vibefinance.data.entity.ShopDiscountOffer
import com.example.vibefinance.data.entity.SubscriptionEntity
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.data.entity.CategoryKind
import com.example.vibefinance.data.entity.CategoryMergeRules
import com.example.vibefinance.data.entity.CategoryMergePlan
import com.example.vibefinance.data.entity.planCategoryMerge
import com.example.vibefinance.data.entity.NotificationTemplate
import com.example.vibefinance.data.entity.TemplateMatchResult
import com.example.vibefinance.util.LocalAppManager
import com.example.vibefinance.util.TransactionRevision
import com.example.vibefinance.util.TransactionSyncMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

object InMemoryDatabase {
    val accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val budgets = MutableStateFlow<List<BudgetEntity>>(emptyList())
    val subscriptions = MutableStateFlow<List<SubscriptionEntity>>(emptyList())
    private val budgetUpdatedAt = mutableMapOf<String, Long>()
    private val subscriptionUpdatedAt = mutableMapOf<Long, Long>()
    private val subscriptionDeletions = mutableMapOf<Long, Long>()

    private fun nextSubscriptionTimestamp(id: Long, now: Long = System.currentTimeMillis()): Long =
        maxOf(now, (subscriptionUpdatedAt[id] ?: 0L) + 1L, (subscriptionDeletions[id] ?: 0L) + 1L)
    val categoryMergeRules = MutableStateFlow(CategoryMergeRules())
    val discountShops = MutableStateFlow<List<DiscountShop>>(emptyList())
    val notificationTemplates = MutableStateFlow<List<NotificationTemplate>>(emptyList())
    val savedAspects = MutableStateFlow<List<String>>(
        listOf("Coffee & Cafe", "Supermarket", "Gas & Fuel", "Electronics", "Dining", "Retail")
    )
    
    var isNotificationLoggingEnabled = true
    val selectedInterceptApps = MutableStateFlow<Set<String>>(emptySet())

    private var nextAccountId = 1L
    private var nextTransactionId = 1L
    private var nextSubscriptionId = 1L
    private var nextDiscountShopId = 1L
    private var persistedTransactions = emptyMap<Long, TransactionEntity>()
    private var transactionRevisions = emptyMap<Long, TransactionRevision>()
    private var transactionDeletions = emptyMap<String, Long>()

    private var appContext: android.content.Context? = null
    internal val diskIoLock = Any()
    private const val DATA_FILE_NAME = "vibefinance_data.json"

    /** A notification action can be the first component started in a new process. */
    fun ensureInitialized(context: android.content.Context) = synchronized(diskIoLock) {
        if (appContext == null) initialize(context)
    }

    fun saveAspect(aspect: String) = synchronized(diskIoLock) {
        val trimmed = aspect.trim()
        if (trimmed.isNotBlank()) {
            savedAspects.update { current ->
                if (current.any { it.equals(trimmed, ignoreCase = true) }) current
                else current + trimmed
            }
            persistToDisk()
        }
    }

    val cashbackRules = MutableStateFlow<Map<String, Double>>(emptyMap())

    private var sharedPrefs: android.content.SharedPreferences? = null

    fun initialize(context: android.content.Context) = synchronized(diskIoLock) {
        appContext = context.applicationContext
        sharedPrefs = com.example.vibefinance.util.CoordinatedPreferences.get(context, "cashback_rules_prefs")
        isNotificationLoggingEnabled = sharedPrefs?.getBoolean("notification_logging_enabled", true) ?: true
        val rulesMap = mutableMapOf<String, Double>()
        sharedPrefs?.all?.forEach { (key, value) ->
            if (key == "selected_intercept_apps" || key == "notification_logging_enabled" || key == "default_intercept_apps_backfilled_v1") {
                // Handled separately
            } else {
                val doubleVal = when (value) {
                    is String -> value.toDoubleOrNull()
                    is Float -> value.toDouble()
                    is Double -> value
                    is Int -> value.toDouble()
                    is Long -> value.toDouble()
                    else -> null
                }
                if (doubleVal != null) {
                    rulesMap[key] = doubleVal
                }
            }
        }
        cashbackRules.value = rulesMap

        val savedAppSet = sharedPrefs?.getStringSet("selected_intercept_apps", null)
        val initialSelection = savedAppSet ?: InterceptableApp.defaultEnabledApps()
        val installedPackages = LocalAppManager.getInstalledPackageNames(context)
        val migratedSelection = migrateInterceptAppSelections(initialSelection, installedPackages)
        val backfilledDefaults = sharedPrefs?.getBoolean("default_intercept_apps_backfilled_v1", false) == true
        val selectedPackages = if (!backfilledDefaults && savedAppSet != null && savedAppSet.isNotEmpty()) {
            val defaultInstalled = migrateInterceptAppSelections(InterceptableApp.defaultEnabledApps(), installedPackages)
            sharedPrefs?.edit()?.putBoolean("default_intercept_apps_backfilled_v1", true)?.apply()
            migratedSelection + defaultInstalled
        } else {
            if (!backfilledDefaults) {
                sharedPrefs?.edit()?.putBoolean("default_intercept_apps_backfilled_v1", true)?.apply()
            }
            migratedSelection
        }
        selectedInterceptApps.value = selectedPackages
        if (savedAppSet != selectedPackages) {
            sharedPrefs?.edit()?.putStringSet("selected_intercept_apps", selectedPackages)?.apply()
        }

        loadFromDisk(context)
    }

    internal fun migrateInterceptAppSelections(
        selection: Set<String>,
        installedPackages: Set<String>
    ): Set<String> {
        val installedByName = installedPackages.associateBy { it.lowercase(Locale.US) }
        return selection.flatMapTo(linkedSetOf()) { selected ->
            val knownApp = InterceptableApp.fromId(selected)
            if (knownApp != null) {
                knownApp.packageKeywords.mapNotNull { keyword ->
                    installedByName[keyword.lowercase(Locale.US)]
                }
            } else {
                listOf(installedByName[selected.lowercase(Locale.US)] ?: selected)
            }
        }
    }

    fun toggleInterceptApp(appId: String) = synchronized(diskIoLock) {
        selectedInterceptApps.update { current ->
            val updated = if (current.contains(appId)) {
                current - appId
            } else {
                current + appId
            }
            sharedPrefs?.edit()?.putStringSet("selected_intercept_apps", updated)?.apply()
            updated
        }
    }

    fun setInterceptApps(appIds: Set<String>) = synchronized(diskIoLock) {
        selectedInterceptApps.value = appIds
        sharedPrefs?.edit()?.putStringSet("selected_intercept_apps", appIds)?.apply()
    }

    fun updateNotificationLoggingEnabled(enabled: Boolean) = synchronized(diskIoLock) {
        isNotificationLoggingEnabled = enabled
        sharedPrefs?.edit()?.putBoolean("notification_logging_enabled", enabled)?.apply()
    }

    fun isPackageInterceptSelected(packageName: String): Boolean {
        if (!isNotificationLoggingEnabled) return false
        if (packageName == "com.android.shell") return true
        val enabledSet = selectedInterceptApps.value
        if (enabledSet.isEmpty()) return false
        val knownApp = InterceptableApp.values().firstOrNull { app ->
            app.packageKeywords.any { keyword ->
                packageName.equals(keyword, ignoreCase = true) ||
                    packageName.startsWith("$keyword.", ignoreCase = true)
            }
        }
        return enabledSet.any { selected ->
            packageName.equals(selected, ignoreCase = true) ||
                (knownApp != null && (selected.equals(knownApp.id, ignoreCase = true) ||
                    knownApp.packageKeywords.any { kw -> selected.equals(kw, ignoreCase = true) }))
        }
    }

    fun isAppInterceptEnabled(packageName: String, title: String, text: String): Boolean {
        if (!isNotificationLoggingEnabled) return false
        if (findMatchingTemplate(packageName, "$title $text".trim()) != null) return true
        if (packageName == "com.android.shell") return true
        val enabledSet = selectedInterceptApps.value
        if (enabledSet.isEmpty()) return false
        val knownApp = InterceptableApp.values().firstOrNull { app ->
            app.packageKeywords.any { keyword ->
                packageName.equals(keyword, ignoreCase = true) ||
                    packageName.startsWith("$keyword.", ignoreCase = true)
            }
        }
        if (enabledSet.none { selected ->
                packageName.equals(selected, ignoreCase = true) ||
                    (knownApp != null && (selected.equals(knownApp.id, ignoreCase = true) ||
                        knownApp.packageKeywords.any { kw -> selected.equals(kw, ignoreCase = true) }))
            }
        ) return false

        // A selected chat app still needs to pass its payment-only notification rules.
        return knownApp?.matches(packageName, title, text) ?: true
    }

    fun saveNotificationTemplate(template: NotificationTemplate) = synchronized(diskIoLock) {
        notificationTemplates.update { current ->
            val existingIndex = current.indexOfFirst { it.id == template.id }
            if (existingIndex >= 0) {
                current.toMutableList().apply { set(existingIndex, template) }
            } else {
                listOf(template) + current
            }
        }
        persistToDisk()
    }

    fun deleteNotificationTemplate(id: String) = synchronized(diskIoLock) {
        notificationTemplates.update { current ->
            current.filterNot { it.id == id }
        }
        persistToDisk()
    }

    fun findMatchingTemplate(packageName: String, text: String): Pair<NotificationTemplate, TemplateMatchResult>? {
        for (tmpl in notificationTemplates.value) {
            if (tmpl.sourcePackage.isBlank() || tmpl.sourcePackage.equals(packageName, ignoreCase = true)) {
                val res = tmpl.match(text)
                if (res != null) {
                    synchronized(diskIoLock) {
                        notificationTemplates.update { list ->
                            list.map { if (it.id == tmpl.id) it.copy(matchCount = it.matchCount + 1) else it }
                        }
                        persistToDisk()
                    }
                    return Pair(tmpl, res)
                }
            }
        }
        return null
    }

    fun setCashbackRule(accountId: Long, category: String, rate: Double?) = synchronized(diskIoLock) {
        val key = "${accountId}_$category"
        cashbackRules.update { current ->
            if (rate == null || rate <= 0.0) {
                sharedPrefs?.edit()?.remove(key)?.apply()
                current - key
            } else {
                sharedPrefs?.edit()?.putString(key, rate.toString())?.apply()
                current + (key to rate)
            }
        }
    }

    fun getCashbackRule(accountId: Long, category: String): Double {
        val catLower = category.lowercase(java.util.Locale.US)
        val matchedGroup = when {
            catLower.contains("food") || catLower.contains("drink") || catLower.contains("grocer") -> "Food"
            catLower.contains("transport") || catLower.contains("transit") || catLower.contains("fuel") || catLower.contains("mtr") -> "Transport"
            catLower.contains("shop") || catLower.contains("retail") || catLower.contains("online") -> "Shopping"
            catLower.contains("entertain") || catLower.contains("movie") || catLower.contains("game") -> "Entertainment"
            else -> "Others"
        }
        return cashbackRules.value["${accountId}_$matchedGroup"] ?: 0.0
    }

    fun clearAllTables() {
        // Account IDs are reused after a reset; never carry old notification routing into them.
        appContext?.let { com.example.vibefinance.service.PendingPaymentStore.clearForDataReplacement(it) }
        synchronized(diskIoLock) {
        accounts.value = emptyList()
        transactions.value = emptyList()
        budgets.value = emptyList()
        subscriptions.value = emptyList()
        budgetUpdatedAt.clear()
        subscriptionUpdatedAt.clear()
        subscriptionDeletions.clear()
        discountShops.value = emptyList()
        cashbackRules.value = emptyMap()
        categoryLimits.value = emptyMap()
        categoryMergeRules.value = CategoryMergeRules()
        nextAccountId = 1L
        nextTransactionId = 1L
        nextSubscriptionId = 1L
        nextDiscountShopId = 1L
        persistToDisk()
        appContext?.let(com.example.vibefinance.service.IncomeReminders::clearForDataReplacement)
        }
    }

    fun insertDiscountShop(shop: DiscountShop): Long = synchronized(diskIoLock) {
        val id = if (shop.id == 0L) nextDiscountShopId++ else shop.id
        val newShop = shop.copy(id = id)
        discountShops.update { it + newShop }
        persistToDisk()
        id
    }

    fun updateDiscountShop(shop: DiscountShop) = synchronized(diskIoLock) {
        discountShops.update { list ->
            list.map { if (it.id == shop.id) shop else it }
        }
        persistToDisk()
    }

    fun deleteDiscountShop(shop: DiscountShop) = synchronized(diskIoLock) {
        discountShops.update { list ->
            list.filter { it.id != shop.id }
        }
        persistToDisk()
    }

    /** Charge and advance one occurrence in one durable snapshot, including missed custom intervals. */
    fun chargeSubscriptionIfDue(expected: SubscriptionEntity, now: Long): Boolean = synchronized(diskIoLock) {
        val stored = subscriptions.value.firstOrNull { it.id == expected.id }
        if (stored != expected || expected.nextPaymentDate > now) return@synchronized false
        com.example.vibefinance.util.SubscriptionSchedule.validate(expected)
        val account = accounts.value.firstOrNull { it.id == expected.accountId } ?: return@synchronized false
        val advanced = com.example.vibefinance.util.SubscriptionSchedule.advance(expected)
        require(advanced > expected.nextPaymentDate)

        if (!expected.isAutoPaid) {
            // Manual deposit / manual payment:
            // If already marked as paid by user for this cycle, advance to next cycle and reset isPaid = false
            if (expected.isPaid) {
                val nextSubscriptions = subscriptions.value.map {
                    if (it.id == expected.id) it.copy(nextPaymentDate = advanced, isPaid = false) else it
                }
                subscriptions.value = nextSubscriptions
                subscriptionUpdatedAt[expected.id] = nextSubscriptionTimestamp(expected.id, now)
                persistToDisk()
                return@synchronized true
            }
            // If still unpaid, do not auto-charge or deduct balance; keep it due
            return@synchronized false
        }

        val charge = TransactionEntity(id = nextTransactionId, amount = expected.amount, category = expected.category,
            timestamp = expected.nextPaymentDate, accountId = expected.accountId,
            description = "Auto-charge: ${expected.name}", groupId = "subscription:${expected.id}:${expected.nextPaymentDate}",
            sourceWasCreditCard = account.type == AccountType.CC)
        val nextSubscriptions = subscriptions.value.map { if (it.id == expected.id) it.copy(nextPaymentDate = advanced, isPaid = false, lastPaidDate = now) else it }
        subscriptionUpdatedAt[expected.id] = nextSubscriptionTimestamp(expected.id, now)
        publishTransactionBatch(emptyList(), listOf(charge), transactions.value + charge, now, nextTransactionId + 1, nextSubscriptions)
        true
    }

    fun insertSubscription(sub: SubscriptionEntity): Long = synchronized(diskIoLock) {
        com.example.vibefinance.util.SubscriptionSchedule.validate(sub)
        val id = nextSubscriptionId++
        val newSub = categoryMergeRules.value.normalize(sub.copy(id = id))
        subscriptions.update { it + newSub }
        subscriptionUpdatedAt[id] = nextSubscriptionTimestamp(id)
        subscriptionDeletions.remove(id)
        persistToDisk()
        id
    }

    fun updateSubscription(sub: SubscriptionEntity) = synchronized(diskIoLock) {
        com.example.vibefinance.util.SubscriptionSchedule.validate(sub)
        val normalized = categoryMergeRules.value.normalize(sub)
        subscriptions.update { list ->
            list.map { if (it.id == sub.id) normalized else it }
        }
        subscriptionUpdatedAt[sub.id] = nextSubscriptionTimestamp(sub.id)
        subscriptionDeletions.remove(sub.id)
        persistToDisk()
    }

    fun deleteSubscription(sub: SubscriptionEntity) = synchronized(diskIoLock) {
        val deletedAt = nextSubscriptionTimestamp(sub.id)
        subscriptions.update { list ->
            list.filter { it.id != sub.id }
        }
        subscriptionUpdatedAt.remove(sub.id)
        subscriptionDeletions[sub.id] = deletedAt
        persistToDisk()
    }

    /** Record a manual renewal and its chosen expiry in the same durable snapshot. */
    fun renewManualSubscription(
        expected: SubscriptionEntity,
        nextEndDate: java.time.LocalDate,
        now: Long = System.currentTimeMillis(),
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ) = synchronized(diskIoLock) {
        val current = subscriptions.value.firstOrNull { it.id == expected.id }
        require(current == expected && !expected.isAutoPaid && !expected.isPaid)
        require(nextEndDate > java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
        val updated = expected.copy(
            nextPaymentDate = nextEndDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            lastPaidDate = now
        )
        require(updated != expected)
        com.example.vibefinance.util.SubscriptionSchedule.validate(updated)
        val account = requireNotNull(accounts.value.firstOrNull { it.id == expected.accountId })
        val charge = TransactionEntity(id = nextTransactionId, amount = expected.amount, category = expected.category,
            timestamp = now, accountId = account.id, description = "Subscription: ${expected.name}",
            groupId = "subscription_renewal:${expected.id}:$nextTransactionId", sourceWasCreditCard = account.type == AccountType.CC)
        val schedule = subscriptions.value.map { if (it.id == expected.id) updated else it }
        subscriptionUpdatedAt[expected.id] = nextSubscriptionTimestamp(expected.id, now)
        publishTransactionBatch(emptyList(), listOf(charge), transactions.value + charge, now, nextTransactionId + 1, schedule)
    }

    /** Sets the paid status of a subscription for the current cycle. Optionally creates or reverts a matching expense. */
    fun setSubscriptionPaidStatus(
        subscriptionId: Long,
        isPaid: Boolean,
        recordExpense: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): Boolean = synchronized(diskIoLock) {
        val current = subscriptions.value.firstOrNull { it.id == subscriptionId } ?: return@synchronized false
        val updatedSub = current.copy(
            isPaid = isPaid,
            lastPaidDate = if (isPaid) (current.lastPaidDate ?: now) else null
        )
        val nextSubscriptions = subscriptions.value.map { if (it.id == subscriptionId) updatedSub else it }

        var nextTxs = transactions.value
        var nextTxId = nextTransactionId
        var nextAccounts = accounts.value

        val manualTxKey = "subscription_manual:${current.id}:${current.nextPaymentDate}"
        if (isPaid && recordExpense) {
            val account = accounts.value.firstOrNull { it.id == current.accountId }
            if (account != null && transactions.value.none { it.groupId == manualTxKey }) {
                val charge = TransactionEntity(
                    id = nextTxId,
                    amount = current.amount,
                    category = current.category,
                    timestamp = now,
                    accountId = current.accountId,
                    description = "Subscription: ${current.name}",
                    groupId = manualTxKey,
                    sourceWasCreditCard = account.type == AccountType.CC
                )
                nextTxId++
                nextTxs = nextTxs + withAccountTypeSnapshot(charge)
                val delta = if (account.type == AccountType.CC) current.amount else -current.amount
                nextAccounts = nextAccounts.map {
                    if (it.id == account.id) it.copy(balance = normalizeMoney(it.balance + delta)) else it
                }
            }
        } else if (!isPaid) {
            val existingTx = transactions.value.firstOrNull { it.groupId == manualTxKey }
            if (existingTx != null) {
                val account = accounts.value.firstOrNull { it.id == existingTx.accountId }
                if (account != null) {
                    val delta = if (account.type == AccountType.CC) -existingTx.amount else existingTx.amount
                    nextAccounts = nextAccounts.map {
                        if (it.id == account.id) it.copy(balance = normalizeMoney(it.balance + delta)) else it
                    }
                }
                nextTxs = nextTxs.filterNot { it.id == existingTx.id }
            }
        }

        subscriptionUpdatedAt[subscriptionId] = nextSubscriptionTimestamp(subscriptionId, now)
        persistToDisk(
            accountsSnapshot = nextAccounts,
            transactionsSnapshot = nextTxs,
            nextTransactionIdSnapshot = nextTxId,
            subscriptionsSnapshot = nextSubscriptions,
            throwOnFailure = true
        )
        accounts.value = nextAccounts
        transactions.value = nextTxs
        nextTransactionId = nextTxId
        subscriptions.value = nextSubscriptions
        true
    }

    fun insertAccount(account: AccountEntity, requireDurable: Boolean = false): Long = synchronized(diskIoLock) {
        val id = nextAccountId
        val updatedAccounts = accounts.value + account.copy(id = id, balance = normalizeMoney(account.balance))
        // The editor acknowledges success only after AtomicFile has finished. Existing callers
        // retain their original persistence policy; the snapshot format and ID allocation are unchanged.
        persistToDisk(accountsSnapshot = updatedAccounts, nextAccountIdSnapshot = id + 1,
            throwOnFailure = requireDurable)
        nextAccountId = id + 1
        accounts.value = updatedAccounts
        id
    }

    fun insertAccounts(accounts: List<AccountEntity>): Map<String, Long> = synchronized(diskIoLock) {
        val created = mutableMapOf<String, Long>()
        val currentAccounts = this.accounts.value.toMutableList()
        val newAccountsToAdd = mutableListOf<AccountEntity>()

        for (acc in accounts) {
            val existing = currentAccounts.find { it.name.equals(acc.name.trim(), ignoreCase = true) }
            if (existing != null) {
                created[acc.name] = existing.id
            } else {
                val id = nextAccountId++
                val newAcc = acc.copy(id = id, balance = normalizeMoney(acc.balance))
                currentAccounts.add(newAcc)
                newAccountsToAdd.add(newAcc)
                created[acc.name] = id
            }
        }
        if (newAccountsToAdd.isNotEmpty()) {
            this.accounts.update { it + newAccountsToAdd }
        }
        persistToDisk()
        created
    }

    fun updateAccount(account: AccountEntity) = synchronized(diskIoLock) {
        val previous = accounts.value.firstOrNull { it.id == account.id }
            ?: throw IllegalArgumentException("Account ${account.id} no longer exists")
        val normalizedAccount = account.copy(balance = normalizeMoney(account.balance))
        val updatedAccounts = accounts.value.map { if (it.id == account.id) normalizedAccount else it }
        val updatedTransactions = snapshotLegacyTypeBeforeEdit(previous, account)
        persistToDisk(
            accountsSnapshot = updatedAccounts,
            transactionsSnapshot = updatedTransactions,
            throwOnFailure = true
        )
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
    }

    /** Save account details and its balance correction together in one durable snapshot. */
    fun updateAccountWithBalanceAdjustment(account: AccountEntity): Long? = synchronized(diskIoLock) {
        val previous = accounts.value.firstOrNull { it.id == account.id }
            ?: throw IllegalArgumentException("Account ${account.id} no longer exists")
        require(account.balance.isFinite()) { "Balance must be a finite amount" }

        val previousCents = (previous.balance * 100.0).roundToLong()
        val requestedCents = (account.balance * 100.0).roundToLong()
        val deltaCents = requestedCents - previousCents
        val updatedAccount = account.copy(
            balance = if (deltaCents == 0L) normalizeMoney(previous.balance) else normalizeMoney(requestedCents / 100.0)
        )
        val adjustment = if (deltaCents != 0L) {
            val delta = deltaCents / 100.0
            TransactionEntity(
                id = nextTransactionId,
                amount = if (account.type == AccountType.CC) delta else -delta,
                category = "Balance Adjustment",
                timestamp = System.currentTimeMillis(),
                accountId = account.id,
                sourceWasCreditCard = account.type == AccountType.CC,
                isExcludedFromDailyBudget = true,
                isBalanceAdjustment = true,
                balanceAdjustmentDelta = delta
            )
        } else null

        val updatedAccounts = accounts.value.map { if (it.id == account.id) updatedAccount else it }
        val previousTransactions = snapshotLegacyTypeBeforeEdit(previous, account)
        val updatedTransactions = if (adjustment != null) previousTransactions + adjustment else previousTransactions
        val updatedNextTransactionId = nextTransactionId + if (adjustment != null) 1L else 0L
        persistToDisk(
            accountsSnapshot = updatedAccounts,
            transactionsSnapshot = updatedTransactions,
            nextTransactionIdSnapshot = updatedNextTransactionId,
            throwOnFailure = true
        )
        nextTransactionId = updatedNextTransactionId
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
        adjustment?.id
    }

    /** Old snapshots lack type fields; freeze their original sign before an account is reclassified. */
    private fun snapshotLegacyTypeBeforeEdit(
        previous: AccountEntity,
        updated: AccountEntity
    ): List<TransactionEntity> {
        if (previous.type == updated.type) return transactions.value
        val wasCreditCard = previous.type == AccountType.CC
        return transactions.value.map { transaction ->
            transaction.copy(
                sourceWasCreditCard = if (transaction.accountId == previous.id) {
                    transaction.sourceWasCreditCard ?: wasCreditCard
                } else transaction.sourceWasCreditCard,
                destinationWasCreditCard = if (transaction.toAccountId == previous.id) {
                    transaction.destinationWasCreditCard ?: wasCreditCard
                } else transaction.destinationWasCreditCard
            )
        }
    }

    /** Apply a delta against the latest balance, so concurrent writers cannot overwrite each other. */
    fun adjustAccountBalance(accountId: Long, delta: Double): Boolean = synchronized(diskIoLock) {
        require(delta.isFinite()) { "Balance delta must be finite" }
        val current = accounts.value.firstOrNull { it.id == accountId } ?: return@synchronized false
        val updatedBalance = current.balance + delta
        require(updatedBalance.isFinite()) { "Resulting balance must be finite" }
        val updatedAccounts = accounts.value.map { account ->
            if (account.id == accountId) account.copy(balance = updatedBalance) else account
        }
        persistToDisk(accountsSnapshot = updatedAccounts, throwOnFailure = true)
        accounts.value = updatedAccounts
        true
    }

    fun updateBalance(id: Long, newBalance: Double) = synchronized(diskIoLock) {
        accounts.update { list ->
            list.map { if (it.id == id) it.copy(balance = newBalance) else it }
        }
        persistToDisk()
    }

    fun batchUpdateBalances(deltas: Map<Long, Double>) = synchronized(diskIoLock) {
        accounts.update { list ->
            list.map { acc ->
                val delta = deltas[acc.id]
                if (delta != null) acc.copy(balance = normalizeMoney(acc.balance + delta)) else acc
            }
        }
        persistToDisk()
    }

    fun deleteAccount(account: AccountEntity) {
        val deleted = synchronized(diskIoLock) {
            val currentAccounts = accounts.value.associateBy { it.id }
            if (account.id !in currentAccounts) return@synchronized false
            val linkedTransactions = transactions.value.filter {
                it.accountId == account.id || it.toAccountId == account.id
            }
            val survivingAccountDeltas = mutableMapOf<Long, Double>()
            val now = System.currentTimeMillis()
            linkedTransactions.filter { it.timestamp <= now && it.toAccountId != null }.forEach { tx ->
                val toId = tx.toAccountId ?: return@forEach
                val otherId = if (tx.accountId == account.id) toId else tx.accountId
                val other = currentAccounts[otherId] ?: return@forEach
                val reversal = if (tx.accountId == account.id) {
                    if (tx.destinationWasCreditCard ?: (other.type == AccountType.CC)) tx.amount else -tx.amount
                } else {
                    if (tx.sourceWasCreditCard ?: (other.type == AccountType.CC)) -tx.amount else tx.amount
                }
                survivingAccountDeltas[otherId] = (survivingAccountDeltas[otherId] ?: 0.0) + reversal
            }
            val survivingTransactions = transactions.value.filterNot {
                it.accountId == account.id || it.toAccountId == account.id
            }
            com.example.vibefinance.util.Reimbursements.validate(survivingTransactions)
            transactions.value = survivingTransactions
            accounts.value = accounts.value.filter { it.id != account.id }.map { existing ->
                existing.copy(balance = normalizeMoney(existing.balance + (survivingAccountDeltas[existing.id] ?: 0.0)))
            }
            cashbackRules.value = cashbackRules.value.filterKeys { !it.startsWith("${account.id}_") }
            sharedPrefs?.let { prefs ->
                prefs.edit().apply {
                    prefs.all.keys.filter { it.startsWith("${account.id}_") }.forEach { remove(it) }
                }.apply()
            }
            persistToDisk()
            true
        }
        if (deleted) {
            appContext?.let { com.example.vibefinance.service.PendingPaymentStore.clearRememberedChoices(it) }
        }
    }

    fun recordReimbursement(original: TransactionEntity?, amount: Double, accountId: Long,
        description: String, requestId: String, receivedAt: Long = System.currentTimeMillis(),
        latitude: Double? = null, longitude: Double? = null, locationName: String? = null): Long = synchronized(diskIoLock) {
        require(requestId.isNotBlank() && requestId.length <= 100)
        val key = "reimbursement:$requestId"
        transactions.value.firstOrNull { it.groupId == key }?.let {
            require(it.isReimbursement && it.reimbursementOf == original?.id && it.amount == -amount && it.accountId == accountId)
            return@synchronized it.id
        }
        if (original != null) {
        require(transactions.value.firstOrNull { it.id == original.id } == original) { "Expense changed; select it again" }
        require(com.example.vibefinance.util.Reimbursements.isExpense(original))
        }
        require(amount.isFinite() && amount > 0 && java.math.BigDecimal.valueOf(amount).stripTrailingZeros().scale() <= 2)
        require(receivedAt in 0..System.currentTimeMillis())
        require(original == null || (original.timestamp <= System.currentTimeMillis() &&
            com.example.vibefinance.util.Reimbursements.expenseOnOrBeforeDay(original.timestamp, receivedAt)))
        val account = requireNotNull(accounts.value.firstOrNull { it.id == accountId })
        require(account.type != AccountType.INVESTMENT) { "Choose a payment account" }
        val credit = TransactionEntity(id = nextTransactionId, amount = -amount, category = original?.category ?: "Reimbursement",
            timestamp = receivedAt, accountId = accountId, description = description.trim(),
            isExcludedFromDailyBudget = original?.isExcludedFromDailyBudget ?: false, reimbursementOf = original?.id,
            isUnlinkedReimbursement = original == null,
            groupId = key, sourceWasCreditCard = account.type == AccountType.CC,
            latitude = latitude, longitude = longitude, locationName = locationName)
        val updated = transactions.value + credit
        com.example.vibefinance.util.Reimbursements.validate(updated)
        publishTransactionBatch(emptyList(), listOf(credit), updated, receivedAt, nextTransactionId + 1)
        credit.id
    }

    fun insertTransaction(transaction: TransactionEntity): Long = synchronized(diskIoLock) {
        val id = nextTransactionId++
        val newTx = withAccountTypeSnapshot(transaction.copy(id = id))
        transactions.update { it + newTx }
        persistToDisk()
        id
    }

    /** Insert a notification expense/transfer and its account balance(s) in the same persisted snapshot. */
    fun insertNotificationExpenseIfAbsent(transaction: TransactionEntity): Boolean = synchronized(diskIoLock) {
        val key = transaction.groupId
        require(key?.startsWith("notification:") == true) { "Missing notification identity" }
        require(transaction.amount.isFinite() && transaction.amount != 0.0) { "Invalid notification amount" }
        if (transactions.value.any { it.groupId == key }) return@synchronized false
        insertTransactionAndBalances(transaction)
    }

    internal fun insertManualIncome(transaction: TransactionEntity, onCommitted: () -> Unit) = synchronized(diskIoLock) {
        require(transaction.amount.isFinite() && transaction.amount < 0 &&
            transaction.toAccountId == null && !transaction.isReimbursement && !transaction.isBalanceAdjustment)
        check(insertTransactionAndBalances(transaction)) { "Income account no longer exists" }
        onCommitted()
    }

    private fun insertTransactionAndBalances(transaction: TransactionEntity): Boolean {
        val account = accounts.value.firstOrNull { it.id == transaction.accountId } ?: return false
        val id = nextTransactionId

        val toAccount = if (transaction.toAccountId != null && transaction.toAccountId != account.id) {
            accounts.value.firstOrNull { it.id == transaction.toAccountId }
        } else null

        val sourceBalanceDelta = when {
            transaction.toAccountId != null -> if (account.type == AccountType.CC) transaction.amount else -transaction.amount
            account.type == AccountType.CC -> transaction.amount
            else -> -transaction.amount
        }

        val toBalanceDelta = if (toAccount != null) {
            if (toAccount.type == AccountType.CC) -transaction.amount else transaction.amount
        } else null

        val updatedBalance = account.balance + sourceBalanceDelta
        require(updatedBalance.isFinite()) { "Resulting balance must be finite" }
        if (toAccount != null && toBalanceDelta != null) {
            require((toAccount.balance + toBalanceDelta).isFinite()) { "Resulting destination balance must be finite" }
        }

        val updatedTransactions = transactions.value + withAccountTypeSnapshot(transaction.copy(id = id))
        val updatedAccounts = accounts.value.map { current ->
            when (current.id) {
                account.id -> current.copy(balance = normalizeMoney(current.balance + sourceBalanceDelta))
                toAccount?.id -> toBalanceDelta?.let { delta -> current.copy(balance = normalizeMoney(current.balance + delta)) } ?: current
                else -> current
            }
        }
        persistToDisk(
            accountsSnapshot = updatedAccounts,
            transactionsSnapshot = updatedTransactions,
            nextTransactionIdSnapshot = id + 1L,
            throwOnFailure = true
        )
        nextTransactionId = id + 1L
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
        return true
    }

    /** Upgrade a recently logged outgoing bank transfer into an atomic Octopus Top-Up transfer. */
    fun upgradeNotificationTransferToTopUp(
        transactionId: Long,
        destinationOctopusId: Long,
        description: String
    ): Boolean = synchronized(diskIoLock) {
        val existing = transactions.value.firstOrNull { it.id == transactionId } ?: return@synchronized false
        if (existing.toAccountId != null || existing.amount <= 0.0) return@synchronized false
        val destination = accounts.value.firstOrNull { it.id == destinationOctopusId } ?: return@synchronized false
        if (destination.id == existing.accountId) return@synchronized false

        val toBalanceDelta = if (destination.type == AccountType.CC) -existing.amount else existing.amount
        require((destination.balance + toBalanceDelta).isFinite()) { "Resulting destination balance must be finite" }

        val updatedTx = withAccountTypeSnapshot(
            existing.copy(
                toAccountId = destination.id,
                category = "Top-up",
                description = description.ifBlank { existing.description },
                isExcludedFromDailyBudget = true
            )
        )
        val updatedTransactions = transactions.value.map { if (it.id == existing.id) updatedTx else it }
        val updatedAccounts = accounts.value.map { current ->
            if (current.id == destination.id) current.copy(balance = normalizeMoney(current.balance + toBalanceDelta)) else current
        }
        persistToDisk(
            accountsSnapshot = updatedAccounts,
            transactionsSnapshot = updatedTransactions,
            throwOnFailure = true
        )
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
        true
    }

    fun insertTransactions(transactions: List<TransactionEntity>) = synchronized(diskIoLock) {
        val newTransactions = transactions.map { tx ->
            val id = if (tx.id == 0L) nextTransactionId++ else tx.id
            if (id >= nextTransactionId) nextTransactionId = id + 1
            withAccountTypeSnapshot(tx.copy(id = id))
        }
        this.transactions.update { it + newTransactions }
        persistToDisk()
    }

    private fun withAccountTypeSnapshot(transaction: TransactionEntity): TransactionEntity {
        val currentAccounts = accounts.value.associateBy { it.id }
        return categoryMergeRules.value.normalize(transaction).copy(
            sourceWasCreditCard = transaction.sourceWasCreditCard
                ?: (currentAccounts[transaction.accountId]?.type == AccountType.CC),
            destinationWasCreditCard = if (transaction.toAccountId == null) null else (
                transaction.destinationWasCreditCard
                    ?: (currentAccounts[transaction.toAccountId]?.type == AccountType.CC)
            )
        )
    }

    data class ImportTransactionDraft(
        val amount: Double,
        val category: String,
        val timestamp: Long,
        val sourceAccountName: String,
        val destinationAccountName: String?,
        val isTransfer: Boolean,
        val isIncome: Boolean,
        val description: String
    )

    /**
     * Validate and stage the entire import, write one AtomicFile snapshot, then publish it.
     * Existing data stays intact if validation, serialization, or disk writing fails.
     */
    fun importFinancialData(
        accountTemplates: List<AccountEntity>,
        drafts: List<ImportTransactionDraft>,
        replaceExisting: Boolean
    ): Int {
        val importedCount = synchronized(diskIoLock) {
        checkNotNull(appContext) { "Storage is not initialized" }
        require(accountTemplates.isNotEmpty() && drafts.isNotEmpty()) { "The file has no importable transactions" }

        var accountIdCursor = nextAccountId
        var transactionIdCursor = nextTransactionId
        val stagedAccounts = (if (replaceExisting) emptyList() else accounts.value).toMutableList()
        val stagedTransactions = (if (replaceExisting) emptyList() else transactions.value).toMutableList()
        val accountsByName = linkedMapOf<String, AccountEntity>()
        stagedAccounts.forEach { existing ->
            val key = existing.name.trim().lowercase(Locale.ROOT)
            require(key !in accountsByName) {
                "Multiple existing accounts are named ${existing.name}; rename one before merging"
            }
            accountsByName[key] = existing
        }

        accountTemplates.forEach { template ->
            val name = template.name.trim()
            require(name.isNotEmpty()) { "An imported account has no name" }
            val key = name.lowercase(Locale.ROOT)
            if (accountsByName[key] == null) {
                val newAccount = template.copy(id = accountIdCursor++, name = name, balance = 0.0)
                stagedAccounts += newAccount
                accountsByName[key] = newAccount
            }
        }

        val stagedById = stagedAccounts.associateBy { it.id }
        val balanceDeltas = mutableMapOf<Long, Double>()
        val now = System.currentTimeMillis()
        drafts.forEach { draft ->
            require(draft.amount.isFinite()) { "An imported amount is invalid" }
            val source = accountsByName[draft.sourceAccountName.trim().lowercase(Locale.ROOT)]
                ?: throw IllegalArgumentException("Unknown source account: ${draft.sourceAccountName}")
            val destination = if (draft.isTransfer) {
                val destinationName = draft.destinationAccountName?.trim().orEmpty()
                require(destinationName.isNotEmpty()) { "A transfer has no destination account" }
                accountsByName[destinationName.lowercase(Locale.ROOT)]
                    ?: throw IllegalArgumentException("Unknown transfer account: $destinationName")
            } else null

            val transaction = TransactionEntity(
                id = transactionIdCursor++,
                amount = draft.amount,
                category = if (destination != null) draft.category else categoryMergeRules.value.resolve(
                    draft.category, if (draft.amount < 0.0) CategoryKind.INCOME else CategoryKind.EXPENSE
                ),
                timestamp = draft.timestamp,
                accountId = source.id,
                toAccountId = destination?.id,
                sourceWasCreditCard = source.type == AccountType.CC,
                destinationWasCreditCard = destination?.let { it.type == AccountType.CC },
                isExcludedFromDailyBudget = draft.isTransfer || draft.isIncome,
                description = draft.description
            )
            stagedTransactions += transaction

            if (transaction.timestamp <= now) {
                val sourceDelta = if (source.type == AccountType.CC) transaction.amount else -transaction.amount
                balanceDeltas[source.id] = (balanceDeltas[source.id] ?: 0.0) + sourceDelta
                if (destination != null) {
                    val destinationType = stagedById.getValue(destination.id).type
                    val destinationDelta = if (destinationType == AccountType.CC) -transaction.amount else transaction.amount
                    balanceDeltas[destination.id] = (balanceDeltas[destination.id] ?: 0.0) + destinationDelta
                }
            }
        }

        val finalAccounts = stagedAccounts.map { account ->
            val rawBalance = account.balance + (balanceDeltas[account.id] ?: 0.0)
            require(rawBalance.isFinite()) { "Imported balance is invalid for ${account.name}" }
            account.copy(balance = normalizeMoney(rawBalance))
        }
        persistToDisk(
            accountsSnapshot = finalAccounts,
            transactionsSnapshot = stagedTransactions,
            nextAccountIdSnapshot = accountIdCursor,
            nextTransactionIdSnapshot = transactionIdCursor,
            throwOnFailure = true
        )
        nextAccountId = accountIdCursor
        nextTransactionId = transactionIdCursor
        accounts.value = finalAccounts
        transactions.value = stagedTransactions
        if (replaceExisting) {
            appContext?.let(com.example.vibefinance.service.IncomeReminders::clearForDataReplacement)
        }
        drafts.size
        }
        if (replaceExisting) {
            // IDs keep increasing so a crash before preference cleanup cannot route an old
            // remembered notification to a different account with the same ID.
            appContext?.let { context ->
                runCatching {
                    com.example.vibefinance.service.PendingPaymentStore.clearForDataReplacement(context)
                }.onFailure { android.util.Log.e("InMemoryDatabase", "Failed to clear old notification choices", it) }
            }
        }
        return importedCount
    }

    fun clearTransactionsAndAccounts() {
        appContext?.let { com.example.vibefinance.service.PendingPaymentStore.clearForDataReplacement(it) }
        synchronized(diskIoLock) {
        accounts.value = emptyList()
        transactions.value = emptyList()
        nextAccountId = 1L
        nextTransactionId = 1L
        persistToDisk()
        appContext?.let(com.example.vibefinance.service.IncomeReminders::clearForDataReplacement)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) = synchronized(diskIoLock) {
        transactions.update { list ->
            list.filter { it.id != transaction.id }
        }
        persistToDisk()
    }

    /** Undo exactly one intercepted event, using its recorded account types, in one disk write. */
    fun undoNotificationPayment(groupId: String): Boolean = synchronized(diskIoLock) {
        require(groupId.startsWith("notification:") && groupId.length > "notification:".length)
        deleteMatchingTransactionsWithBalances { it.groupId == groupId }
    }

    fun deleteTransactionWithBalances(id: Long): Boolean = synchronized(diskIoLock) {
        deleteMatchingTransactionsWithBalances { it.id == id }
    }

    /**
     * Identifies exact duplicate transaction records (same timestamp, amount, accounts, category,
     * description, and adjustment/reimbursement flags) introduced by legacy sync key mismatches.
     * Never flags a transaction ID that is referenced as a parent expense by a reimbursement.
     */
    fun findExactDuplicateTransactionIds(source: List<TransactionEntity> = transactions.value): List<Long> {
        val referencedExpenseIds = source.mapNotNullTo(mutableSetOf()) { it.reimbursementOf }
        data class ExactDuplicateKey(
            val timestamp: Long,
            val amountCents: Long,
            val accountId: Long,
            val toAccountId: Long?,
            val category: String,
            val description: String,
            val isBalanceAdjustment: Boolean,
            val balanceAdjustmentDeltaCents: Long?,
            val isExcludedFromDailyBudget: Boolean,
            val reimbursementOf: Long?,
            val isUnlinkedReimbursement: Boolean,
        )
        val duplicates = mutableListOf<Long>()
        source.groupBy { tx ->
            ExactDuplicateKey(
                timestamp = tx.timestamp,
                amountCents = (tx.amount * 100.0).roundToLong(),
                accountId = tx.accountId,
                toAccountId = tx.toAccountId,
                category = tx.category,
                description = tx.description,
                isBalanceAdjustment = tx.isBalanceAdjustment,
                balanceAdjustmentDeltaCents = tx.balanceAdjustmentDelta?.let { (it * 100.0).roundToLong() },
                isExcludedFromDailyBudget = tx.isExcludedFromDailyBudget,
                reimbursementOf = tx.reimbursementOf,
                isUnlinkedReimbursement = tx.isUnlinkedReimbursement,
            )
        }.values.forEach { group ->
            if (group.size > 1) {
                val ordered = group.sortedWith(
                    compareByDescending<TransactionEntity> { it.id in referencedExpenseIds }
                        .thenBy { it.id }
                )
                ordered.drop(1).forEach { dup ->
                    if (dup.id !in referencedExpenseIds) {
                        duplicates += dup.id
                    }
                }
            }
        }
        return duplicates
    }

    /**
     * Removes exact duplicate transaction records WITHOUT modifying any account balances,
     * and persists deletion tombstones so Google Drive Sync will not restore them.
     */
    fun removeExactDuplicatesWithoutChangingBalances(): Int = synchronized(diskIoLock) {
        val duplicateIds = findExactDuplicateTransactionIds(transactions.value).toSet()
        if (duplicateIds.isEmpty()) return@synchronized 0
        val updatedTransactions = transactions.value.filterNot { it.id in duplicateIds }
        com.example.vibefinance.util.Reimbursements.validate(updatedTransactions)
        persistToDisk(transactionsSnapshot = updatedTransactions, throwOnFailure = true)
        transactions.value = updatedTransactions
        duplicateIds.size
    }

    private fun deleteMatchingTransactionsWithBalances(matches: (TransactionEntity) -> Boolean): Boolean {
        val removed = transactions.value.filter(matches)
        if (removed.isEmpty()) return false
        val currentAccounts = accounts.value.associateBy { it.id }
        val deltas = mutableMapOf<Long, Double>()
        fun refund(id: Long, delta: Double) { deltas[id] = (deltas[id] ?: 0.0) + delta }
        removed.forEach { tx ->
            if (tx.timestamp <= System.currentTimeMillis()) {
                if (tx.isBalanceAdjustment) {
                    refund(tx.accountId, -requireNotNull(tx.balanceAdjustmentDelta))
                } else {
                    val sourceIsCredit = tx.sourceWasCreditCard ?: (currentAccounts[tx.accountId]?.type == AccountType.CC)
                    refund(tx.accountId, tx.amount * if (sourceIsCredit) -1.0 else 1.0)
                    tx.toAccountId?.let { destination ->
                        val destinationIsCredit = tx.destinationWasCreditCard ?: (currentAccounts[destination]?.type == AccountType.CC)
                        refund(destination, tx.amount * if (destinationIsCredit) 1.0 else -1.0)
                    }
                }
            }
        }
        val updatedAccounts = accounts.value.map { account ->
            val rawBalance = account.balance + (deltas[account.id] ?: 0.0)
            require(rawBalance.isFinite()) { "Resulting balance must be finite" }
            account.copy(balance = normalizeMoney(rawBalance))
        }
        val updatedTransactions = transactions.value.filterNot(matches)
        com.example.vibefinance.util.Reimbursements.validate(updatedTransactions)
        persistToDisk(accountsSnapshot = updatedAccounts, transactionsSnapshot = updatedTransactions, throwOnFailure = true)
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
        return true
    }

    /** A category-only action cannot overwrite concurrent edits to amount or account. */
    fun changeNotificationCategory(groupId: String, category: String): Boolean = synchronized(diskIoLock) {
        require(category.isNotBlank() && category.length <= 200)
        val stored = transactions.value.singleOrNull { it.groupId == groupId } ?: return@synchronized false
        val updated = categoryMergeRules.value.normalize(stored.copy(category = category.trim()))
        val updatedTransactions = transactions.value.map { if (it.id == stored.id) updated else it }
        persistToDisk(transactionsSnapshot = updatedTransactions, throwOnFailure = true)
        transactions.value = updatedTransactions
        true
    }

    /** Updates the location coordinates and address name of a transaction by its notification groupId. */
    fun updateTransactionLocationByGroupId(
        groupId: String,
        latitude: Double,
        longitude: Double,
        locationName: String?,
        startLatitude: Double? = null,
        startLongitude: Double? = null,
        startLocationName: String? = null
    ): Boolean = synchronized(diskIoLock) {
        val stored = transactions.value.firstOrNull { it.groupId == groupId } ?: return@synchronized false
        val updated = stored.copy(
            latitude = latitude,
            longitude = longitude,
            locationName = locationName,
            startLatitude = startLatitude ?: stored.startLatitude,
            startLongitude = startLongitude ?: stored.startLongitude,
            startLocationName = startLocationName ?: stored.startLocationName
        )
        val updatedTransactions = transactions.value.map { if (it.id == stored.id) updated else it }
        persistToDisk(transactionsSnapshot = updatedTransactions, throwOnFailure = true)
        transactions.value = updatedTransactions
        true
    }

    /** Persist an edit and both account effects together; publish only after the write succeeds. */
    fun updateTransactionWithBalances(newTx: TransactionEntity, oldTx: TransactionEntity,
        repaymentExpense: TransactionEntity? = null) = synchronized(diskIoLock) {
        val stored = transactions.value.firstOrNull { it.id == oldTx.id }
            ?: throw IllegalArgumentException("Transaction no longer exists")
        require(stored == oldTx) { "Transaction changed while editing; reopen it" }
        if (newTx.reimbursementOf != null) {
            val original = requireNotNull(transactions.value.firstOrNull { it.id == newTx.reimbursementOf })
            require(repaymentExpense == null || original == repaymentExpense) { "Original expense changed; select it again" }
            require(newTx.reimbursementOf == oldTx.reimbursementOf || repaymentExpense != null) { "Select the original expense" }
            require(newTx.timestamp <= System.currentTimeMillis() && original.timestamp <= System.currentTimeMillis()) { "A repayment and its expense must have been posted" }
        }
        require(!newTx.isReimbursement || newTx.timestamp <= System.currentTimeMillis())
        require(newTx.id == oldTx.id) { "An edit must keep the transaction ID" }
        require(newTx.amount.isFinite() && newTx.amount != 0.0) { "Amount must be finite and nonzero" }
        val currentAccounts = accounts.value.associateBy { it.id }
        require(newTx.accountId in currentAccounts) { "Source account no longer exists" }
        require(!newTx.isReimbursement || currentAccounts.getValue(newTx.accountId).type != AccountType.INVESTMENT) {
            "Choose a payment account"
        }
        if (newTx.toAccountId != null) {
            require(newTx.accountId != newTx.toAccountId && newTx.toAccountId in currentAccounts) {
                "A transfer needs two different existing accounts"
            }
        }
        val canKeepAaSplit = newTx.amount > 0.0 && newTx.toAccountId == null && !newTx.isBalanceAdjustment && !newTx.isReimbursement
        val normalizedAaCount = newTx.aaSplitCount?.takeIf { canKeepAaSplit && it in 2..20 }
        val normalizedAaUserShare = if (normalizedAaCount != null) {
            newTx.aaUserShare?.takeIf { it.isFinite() && it >= 0.0 }?.coerceIn(0.0, kotlin.math.abs(newTx.amount))
        } else null
        val updated = withAccountTypeSnapshot(newTx.copy(
            statementCycleOffset = stored.statementCycleOffset.takeIf {
                newTx.accountId == stored.accountId && newTx.toAccountId == null && !newTx.isBalanceAdjustment
            },
            sourceWasCreditCard = if (newTx.accountId == oldTx.accountId) newTx.sourceWasCreditCard else null,
            destinationWasCreditCard = if (newTx.toAccountId == oldTx.toAccountId) newTx.destinationWasCreditCard else null,
            notificationPackage = newTx.notificationPackage ?: stored.notificationPackage,
            notificationTitle = newTx.notificationTitle ?: stored.notificationTitle,
            notificationText = newTx.notificationText ?: stored.notificationText,
            receiptImagePath = newTx.receiptImagePath ?: stored.receiptImagePath,
            aaSplitCount = normalizedAaCount,
            aaTipPercent = if (normalizedAaCount != null) newTx.aaTipPercent.coerceIn(0, 100) else 0,
            aaParticipantNames = if (normalizedAaCount != null) newTx.aaParticipantNames?.takeIf { it.isNotBlank() } else null,
            aaUserShare = normalizedAaUserShare
        ))
        val now = System.currentTimeMillis()
        val deltas = mutableMapOf<Long, Double>()
        fun addDelta(id: Long, delta: Double) { deltas[id] = (deltas[id] ?: 0.0) + delta }
        fun apply(tx: TransactionEntity, direction: Double) {
            if (tx.timestamp > now) return
            if (tx.isBalanceAdjustment) {
                addDelta(tx.accountId, direction * requireNotNull(tx.balanceAdjustmentDelta))
                return
            }
            val sourceIsCredit = tx.sourceWasCreditCard ?: (currentAccounts[tx.accountId]?.type == AccountType.CC)
            addDelta(tx.accountId, direction * tx.amount * if (sourceIsCredit) 1.0 else -1.0)
            tx.toAccountId?.let { destination ->
                val destinationIsCredit = tx.destinationWasCreditCard ?: (currentAccounts[destination]?.type == AccountType.CC)
                addDelta(destination, direction * tx.amount * if (destinationIsCredit) -1.0 else 1.0)
            }
        }
        apply(stored, -1.0)
        apply(updated, 1.0)
        val updatedAccounts = accounts.value.map { account ->
            val rawBalance = account.balance + (deltas[account.id] ?: 0.0)
            require(rawBalance.isFinite()) { "Resulting balance must be finite" }
            account.copy(balance = normalizeMoney(rawBalance))
        }
        val updatedTransactions = transactions.value.map {
            when {
                it.id == updated.id -> updated
                // Keep linked repayments aligned if the parent expense's budget-inclusion flag is toggled.
                it.reimbursementOf == updated.id &&
                    it.isExcludedFromDailyBudget != updated.isExcludedFromDailyBudget ->
                    it.copy(isExcludedFromDailyBudget = updated.isExcludedFromDailyBudget)
                else -> it
            }
        }
        com.example.vibefinance.util.Reimbursements.validate(updatedTransactions)
        persistToDisk(accountsSnapshot = updatedAccounts, transactionsSnapshot = updatedTransactions, throwOnFailure = true)
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
    }

    /** Compare frozen records, stage every change, then persist and publish once. */
    fun batchTransactions(expected: List<TransactionEntity>, operation: BatchTransactionOperation): DeletedTransactionBatch? = synchronized(diskIoLock) {
        require(expected.isNotEmpty() && expected.map { it.id }.distinct().size == expected.size)
        val stored = transactions.value.associateBy { it.id }
        require(expected.all { stored[it.id] == it }) { "Selection changed; select the records again" }
        val currentAccounts = accounts.value.associateBy { it.id }
        require(expected.all { it.accountId in currentAccounts && (it.toAccountId == null || it.toAccountId in currentAccounts) })
        if (operation !is BatchTransactionOperation.Delete) {
            require(expected.all { it.toAccountId == null && !it.isBalanceAdjustment && it.amount != 0.0 })
        }
        val replacements = when (operation) {
            BatchTransactionOperation.Delete -> emptyList()
            is BatchTransactionOperation.Category -> {
                require(operation.category.isNotBlank() && operation.category.length <= 200)
                require(expected.all { it.amount > 0 } || expected.all { it.amount < 0 })
                expected.map { categoryMergeRules.value.normalize(it.copy(category = operation.category.trim())) }
            }
            is BatchTransactionOperation.Account -> {
                require(operation.accountId in currentAccounts) { "Account no longer exists" }
                expected.map { it.copy(accountId = operation.accountId,
                    statementCycleOffset = it.statementCycleOffset.takeIf { _ -> it.accountId == operation.accountId },
                    sourceWasCreditCard = if (it.accountId == operation.accountId) it.sourceWasCreditCard
                        else currentAccounts.getValue(operation.accountId).type == AccountType.CC) }
            }
        }
        val now = System.currentTimeMillis()
        val ids = expected.map { it.id }.toSet()
        val updatedTransactions = transactions.value.filterNot { it.id in ids } + replacements
        val deletedBatch = if (operation is BatchTransactionOperation.Delete) {
            DeletedTransactionBatch(expected.toList(), now, transactionRevisions.filterKeys { it in ids }.mapValues { it.value.key })
        } else null
        publishTransactionBatch(expected, replacements, updatedTransactions, now)
        deletedBatch
    }

    fun restoreTransactionBatch(batch: DeletedTransactionBatch) = synchronized(diskIoLock) {
        val records = batch.records
        require(records.isNotEmpty() && records.map { it.id }.distinct().size == records.size)
        val ids = transactions.value.map { it.id }.toSet()
        val accountIds = accounts.value.map { it.id }.toSet()
        require(records.all { it.id > 0 && it.id !in ids && it.accountId in accountIds &&
            (it.toAccountId == null || it.toAccountId in accountIds) }) { "Cannot restore changed accounts or duplicate records" }
        publishTransactionBatch(emptyList(), records, transactions.value + records, batch.appliedThrough,
            maxOf(nextTransactionId, records.maxOf { it.id } + 1), restoredSyncKeys = batch.syncKeys)
    }

    private fun publishTransactionBatch(
        removed: List<TransactionEntity>, added: List<TransactionEntity>, updatedTransactions: List<TransactionEntity>,
        appliedThrough: Long, nextId: Long = nextTransactionId,
        subscriptionUpdates: List<SubscriptionEntity>? = null,
        restoredSyncKeys: Map<Long, String> = emptyMap()
    ) {
        com.example.vibefinance.util.Reimbursements.validate(updatedTransactions)
        val byId = accounts.value.associateBy { it.id }
        val deltas = mutableMapOf<Long, Double>()
        fun delta(id: Long, value: Double) { deltas[id] = (deltas[id] ?: 0.0) + value }
        fun apply(tx: TransactionEntity, direction: Double) {
            require(tx.amount.isFinite())
            if (tx.timestamp > appliedThrough) return
            if (tx.isBalanceAdjustment) {
                val adjustment = requireNotNull(tx.balanceAdjustmentDelta)
                require(adjustment.isFinite())
                delta(tx.accountId, direction * adjustment)
            } else {
                val credit = tx.sourceWasCreditCard ?: (byId.getValue(tx.accountId).type == AccountType.CC)
                delta(tx.accountId, direction * tx.amount * if (credit) 1.0 else -1.0)
                tx.toAccountId?.let { id ->
                    val destinationCredit = tx.destinationWasCreditCard ?: (byId.getValue(id).type == AccountType.CC)
                    delta(id, direction * tx.amount * if (destinationCredit) -1.0 else 1.0)
                }
            }
        }
        removed.forEach { apply(it, -1.0) }
        added.forEach { apply(it, 1.0) }
        val updatedAccounts = accounts.value.map {
            val rawBalance = it.balance + (deltas[it.id] ?: 0.0)
            require(rawBalance.isFinite())
            it.copy(balance = normalizeMoney(rawBalance))
        }
        persistToDisk(accountsSnapshot = updatedAccounts, transactionsSnapshot = updatedTransactions,
            nextTransactionIdSnapshot = nextId, subscriptionsSnapshot = subscriptionUpdates,
            throwOnFailure = true, restoredSyncKeys = restoredSyncKeys)
        nextTransactionId = nextId
        accounts.value = updatedAccounts
        transactions.value = updatedTransactions
        subscriptionUpdates?.let { subscriptions.value = it }
    }

    fun setStatementCycleOffset(expected: TransactionEntity, offset: Int?) = synchronized(diskIoLock) {
        val normalized = offset?.takeUnless { it == 0 }
        require(normalized == null || normalized in com.example.vibefinance.util.CreditCardCycleCalculator.VALID_OFFSET_RANGE)
        val stored = transactions.value.firstOrNull { it.id == expected.id }
        require(stored != null && stored == expected && stored.toAccountId == null &&
            !stored.isBalanceAdjustment && stored.timestamp <= System.currentTimeMillis())
        require(accounts.value.any { it.id == stored.accountId && it.type == AccountType.CC })
        if (stored.statementCycleOffset == normalized) return@synchronized
        val updated = transactions.value.map { if (it.id == stored.id) it.copy(statementCycleOffset = normalized) else it }
        persistToDisk(transactionsSnapshot = updated, throwOnFailure = true)
        transactions.value = updated
    }

    /** Atomically updates statementCycleOffset for multiple credit card transactions in one disk write. */
    fun batchSetStatementCycleOffsets(updates: Map<TransactionEntity, Int?>): Int = synchronized(diskIoLock) {
        if (updates.isEmpty()) return@synchronized 0
        val now = System.currentTimeMillis()
        val ccAccountIds = accounts.value.asSequence()
            .filter { it.type == AccountType.CC }
            .mapTo(mutableSetOf()) { it.id }
        val byId = transactions.value.associateBy { it.id }
        val targetOffsets = mutableMapOf<Long, Int?>()
        updates.forEach { (expected, rawOffset) ->
            val normalized = rawOffset?.takeUnless { it == 0 }
            require(normalized == null || normalized in com.example.vibefinance.util.CreditCardCycleCalculator.VALID_OFFSET_RANGE) {
                "Statement cycle offset out of supported range"
            }
            val stored = byId[expected.id]
            require(
                stored != null && stored == expected && stored.toAccountId == null &&
                    !stored.isBalanceAdjustment && stored.timestamp <= now &&
                    stored.accountId in ccAccountIds
            ) { "Transaction changed while updating statement period; reopen and try again" }
            if (stored.statementCycleOffset != normalized) {
                targetOffsets[stored.id] = normalized
            }
        }
        if (targetOffsets.isEmpty()) return@synchronized 0
        val updated = transactions.value.map { tx ->
            if (tx.id in targetOffsets) tx.copy(statementCycleOffset = targetOffsets[tx.id]) else tx
        }
        persistToDisk(transactionsSnapshot = updated, throwOnFailure = true)
        transactions.value = updated
        targetOffsets.size
    }

    fun updateTransaction(transaction: TransactionEntity) = synchronized(diskIoLock) {
        val normalized = categoryMergeRules.value.normalize(transaction)
        val updated = transactions.value.map { if (it.id == transaction.id) normalized else it }
        com.example.vibefinance.util.Reimbursements.validate(updated)
        transactions.value = updated
        persistToDisk()
    }

    fun deleteTransactionsByGroupId(groupId: String) = synchronized(diskIoLock) {
        val updated = transactions.value.filter { it.groupId != groupId }
        com.example.vibefinance.util.Reimbursements.validate(updated)
        transactions.value = updated
        persistToDisk()
    }

    fun insertBudget(budget: BudgetEntity) = synchronized(diskIoLock) {
        budgets.update { list ->
            val existing = list.find { it.id == budget.id }
            val replacement = if (existing != null && existing.startDate == budget.startDate && existing.endDate == budget.endDate) {
                var b = budget
                if (budget.estimatedIncome == null && existing.estimatedIncome != null) {
                    b = b.copy(estimatedIncome = existing.estimatedIncome)
                }
                if (budget.categoryBudgetsJson == "{}" && existing.categoryBudgetsJson != "{}") {
                    b = b.copy(categoryBudgetsJson = existing.categoryBudgetsJson)
                }
                b
            } else budget
            if (existing != null) {
                list.map { if (it.id == budget.id) replacement else it }
            } else {
                list + budget
            }
        }
        budgetUpdatedAt[budget.id] = System.currentTimeMillis()
        persistToDisk()
    }

    // An empty map here explicitly removes the last limit. General budget edits retain limits.
    fun setPeriodCategoryBudgets(startDate: Long, endDate: Long, limits: Map<String, Double>) =
        synchronized(diskIoLock) {
            require(limits.values.all { it.isFinite() && it > 0.0 })
            val current = budgets.value.single { it.id == "ACTIVE_PERIOD" }
            require(current.startDate == startDate && current.endDate == endDate) { "Budget period has changed" }
            val updated = current.copy(categoryBudgetsJson = BudgetEntity.encodeCategoryBudgets(limits))
            val replacement = budgets.value.map { if (it.id == current.id) updated else it }
            budgetUpdatedAt[current.id] = System.currentTimeMillis()
            persistToDisk(budgetsSnapshot = replacement, throwOnFailure = true)
            budgets.value = replacement
        }

    fun setPeriodIncomeEstimate(startDate: Long, endDate: Long, amount: Double?) = synchronized(diskIoLock) {
        require(amount == null || (amount.isFinite() && amount >= 0.0))
        val current = budgets.value.single { it.id == "ACTIVE_PERIOD" }
        require(current.startDate == startDate && current.endDate == endDate) { "Budget period has changed" }
        val replacement = budgets.value.map { if (it.id == current.id) it.copy(estimatedIncome = amount) else it }
        budgetUpdatedAt[current.id] = System.currentTimeMillis()
        persistToDisk(budgetsSnapshot = replacement, throwOnFailure = true)
        budgets.value = replacement
    }

    val categoryLimits = MutableStateFlow<Map<String, Double>>(emptyMap())

    fun setCategoryLimit(category: String, limit: Double?) = synchronized(diskIoLock) {
        val canonical = categoryMergeRules.value.resolve(category, CategoryKind.EXPENSE)
        categoryLimits.update { current ->
            if (limit == null || limit <= 0.0) {
                current - canonical
            } else {
                current + (canonical to limit)
            }
        }
        persistToDisk()
    }

    /** Persist all category changes together before publishing; balances and IDs never change. */
    fun mergeCategories(kind: CategoryKind, sources: Set<String>, target: String): CategoryMergePlan = synchronized(diskIoLock) {
        val plan = planCategoryMerge(kind, sources, target, transactions.value, subscriptions.value,
            categoryLimits.value, categoryMergeRules.value)
        persistToDisk(transactionsSnapshot = plan.transactions, subscriptionsSnapshot = plan.subscriptions,
            categoryLimitsSnapshot = plan.limits, categoryRulesSnapshot = plan.rules, throwOnFailure = true)
        transactions.value = plan.transactions
        subscriptions.value = plan.subscriptions
        categoryLimits.value = plan.limits
        categoryMergeRules.value = plan.rules
        plan
    }

    private fun persistToDisk(
        accountsSnapshot: List<AccountEntity>? = null,
        budgetsSnapshot: List<BudgetEntity>? = null,
        transactionsSnapshot: List<TransactionEntity>? = null,
        subscriptionsSnapshot: List<SubscriptionEntity>? = null,
        categoryLimitsSnapshot: Map<String, Double>? = null,
        categoryRulesSnapshot: CategoryMergeRules? = null,
        nextAccountIdSnapshot: Long? = null,
        nextTransactionIdSnapshot: Long? = null,
        throwOnFailure: Boolean = false,
        restoredSyncKeys: Map<Long, String> = emptyMap()
    ) = synchronized(diskIoLock) {
        val ctx = appContext ?: if (throwOnFailure) {
            throw IllegalStateException("Storage is not initialized")
        } else return@synchronized
        try {
            val root = JSONObject()
            root.put("nextAccountId", nextAccountIdSnapshot ?: nextAccountId)
            root.put("nextTransactionId", nextTransactionIdSnapshot ?: nextTransactionId)
            root.put("nextSubscriptionId", nextSubscriptionId)
            root.put("nextDiscountShopId", nextDiscountShopId)
            root.put("creditCardSourceTransfersReconciled", true)

            // accounts
            val accountsArr = JSONArray()
            for (acc in accountsSnapshot ?: accounts.value) {
                val obj = JSONObject()
                obj.put("id", acc.id)
                obj.put("name", acc.name)
                acc.nickname?.let { obj.put("nickname", it) }
                obj.put("type", acc.type.name)
                obj.put("balance", acc.balance)
                obj.put("icon", acc.icon)
                acc.creditLimit?.let { obj.put("creditLimit", it) }
                acc.billingDate?.let { obj.put("billingDate", it) }
                acc.paymentDate?.let { obj.put("paymentDate", it) }
                acc.paymentDeadline?.let { obj.put("paymentDeadline", it) }
                acc.cardTheme?.let { obj.put("cardTheme", it) }
                acc.accentColorKey?.let { obj.put("accentColorKey", it) }
                acc.cardLast4?.let { obj.put("cardLast4", it) }
                acc.cardProtocol?.let { obj.put("cardProtocol", it) }
                acc.cardIssuer?.let { obj.put("cardIssuer", it) }
                acc.cardPattern?.let { obj.put("cardPattern", it) }
                acc.cardImageUri?.let { obj.put("cardImageUri", it) }
                acc.customImageAspectRatio?.let { obj.put("customImageAspectRatio", it) }
                obj.put("cardBgOffsetX", acc.cardBgOffsetX.toDouble())
                obj.put("cardBgOffsetY", acc.cardBgOffsetY.toDouble())
                obj.put("cardBgScale", acc.cardBgScale.toDouble())
                acc.minSpendThreshold?.let { obj.put("minSpendThreshold", it) }
                acc.linkedAppPackage?.let { obj.put("linkedAppPackage", it) }
                acc.notificationAliases?.let { obj.put("notificationAliases", it) }
                accountsArr.put(obj)
            }
            root.put("accounts", accountsArr)

            // transactions
            val currentTransactions = (transactionsSnapshot ?: transactions.value).associateBy { it.id }
            val now = System.currentTimeMillis()
            val deletions = transactionDeletions.toMutableMap()
            transactionRevisions.forEach { (id, revision) ->
                if (id !in currentTransactions) {
                    deletions[revision.key] = maxOf(now, revision.modifiedAt + 1, deletions.getOrDefault(revision.key, 0L) + 1)
                }
            }
            val revisions = currentTransactions.mapValues { (id, tx) ->
                val previous = transactionRevisions[id]
                if (previous != null && persistedTransactions[id] == tx) {
                    previous
                } else {
                    val key = previous?.key ?: restoredSyncKeys[id] ?: UUID.randomUUID().toString()
                    TransactionRevision(key, maxOf(now, (previous?.modifiedAt ?: 0L) + 1, deletions.getOrDefault(key, 0L) + 1))
                }
            }
            val txArr = JSONArray()
            for (tx in currentTransactions.values) {
                val obj = JSONObject()
                obj.put("id", tx.id)
                val revision = revisions.getValue(tx.id)
                obj.put(TransactionSyncMetadata.KEY, revision.key)
                obj.put(TransactionSyncMetadata.MODIFIED_AT, revision.modifiedAt)
                obj.put("amount", tx.amount)
                tx.reimbursementOf?.let { obj.put("reimbursementOf", it) }
                obj.put("isUnlinkedReimbursement", tx.isUnlinkedReimbursement)
                obj.put("category", tx.category)
                obj.put("timestamp", tx.timestamp)
                obj.put("accountId", tx.accountId)
                tx.toAccountId?.let { obj.put("toAccountId", it) }
                tx.sourceWasCreditCard?.let { obj.put("sourceWasCreditCard", it) }
                tx.destinationWasCreditCard?.let { obj.put("destinationWasCreditCard", it) }
                obj.put("isExcludedFromDailyBudget", tx.isExcludedFromDailyBudget)
                obj.put("isBalanceAdjustment", tx.isBalanceAdjustment)
                tx.balanceAdjustmentDelta?.let { obj.put("balanceAdjustmentDelta", it) }
                obj.put("description", tx.description)
                tx.customIcon?.let { obj.put("customIcon", it) }
                tx.installmentNumber?.let { obj.put("installmentNumber", it) }
                tx.totalInstallments?.let { obj.put("totalInstallments", it) }
                tx.groupId?.let { obj.put("groupId", it) }
                tx.latitude?.let { obj.put("latitude", it) }
                tx.longitude?.let { obj.put("longitude", it) }
                tx.locationName?.let { obj.put("locationName", it) }
                tx.startLatitude?.let { obj.put("startLatitude", it) }
                tx.startLongitude?.let { obj.put("startLongitude", it) }
                tx.startLocationName?.let { obj.put("startLocationName", it) }
                tx.statementCycleOffset?.let { obj.put("statementCycleOffset", it) }
                tx.notificationPackage?.let { obj.put("notificationPackage", it) }
                tx.notificationTitle?.let { obj.put("notificationTitle", it) }
                tx.notificationText?.let { obj.put("notificationText", it) }
                tx.receiptImagePath?.let { obj.put("receiptImagePath", it) }
                tx.aaSplitCount?.takeIf { it in 2..20 }?.let { count ->
                    obj.put("aaSplitCount", count)
                    if (tx.aaTipPercent in 1..100) obj.put("aaTipPercent", tx.aaTipPercent)
                    tx.aaParticipantNames?.takeIf { it.isNotBlank() }?.let { obj.put("aaParticipantNames", it) }
                    tx.aaUserShare?.takeIf { it.isFinite() && it >= 0.0 }?.let { obj.put("aaUserShare", it) }
                }
                txArr.put(obj)
            }
            root.put("transactions", txArr)
            root.put(TransactionSyncMetadata.DELETIONS, JSONObject(deletions))

            // budgets
            val budgetsArr = JSONArray()
            for (b in budgetsSnapshot ?: budgets.value) {
                val obj = JSONObject()
                obj.put("id", b.id)
                obj.put("totalBudgetAmount", b.totalBudgetAmount)
                obj.put("startDate", b.startDate)
                obj.put("endDate", b.endDate)
                obj.put("rolloverMode", b.rolloverMode.name)
                b.estimatedIncome?.let { obj.put("estimatedIncome", it) }
                if (b.categoryBudgetsJson != "{}") {
                    obj.put("categoryBudgetsJson", b.categoryBudgetsJson)
                }
                budgetUpdatedAt[b.id]?.takeIf { it > 0L }?.let { obj.put("updatedAt", it) }
                budgetsArr.put(obj)
            }
            root.put("budgets", budgetsArr)

            // subscriptions
            val subsArr = JSONArray()
            for (s in subscriptionsSnapshot ?: subscriptions.value) {
                val obj = JSONObject()
                obj.put("id", s.id)
                obj.put("name", s.name)
                obj.put("amount", s.amount)
                obj.put("category", s.category)
                obj.put("frequency", s.frequency)
                obj.put("interval", s.interval)
                obj.put("nextPaymentDate", s.nextPaymentDate)
                obj.put("accountId", s.accountId)
                obj.put("isPaid", s.isPaid)
                obj.put("isAutoPaid", s.isAutoPaid)
                s.lastPaidDate?.let { obj.put("lastPaidDate", it) }
                s.iconPackageName?.takeIf { it.isNotBlank() }?.let { obj.put("iconPackageName", it) }
                s.billingChannel?.takeIf { it.isNotBlank() }?.let { obj.put("billingChannel", it) }
                s.billingChannelCustom?.takeIf { it.isNotBlank() }?.let { obj.put("billingChannelCustom", it) }
                subscriptionUpdatedAt[s.id]?.takeIf { it > 0L }?.let { obj.put("updatedAt", it) }
                subsArr.put(obj)
            }
            root.put("subscriptions", subsArr)
            val subDeletionsObj = JSONObject()
            for ((subId, deletedAt) in subscriptionDeletions) {
                if (deletedAt > 0L) subDeletionsObj.put(subId.toString(), deletedAt)
            }
            root.put("subscriptionDeletions", subDeletionsObj)

            // categoryLimits
            val catLimitsObj = JSONObject()
            for ((cat, limit) in categoryLimitsSnapshot ?: categoryLimits.value) {
                catLimitsObj.put(cat, limit)
            }
            root.put("categoryLimits", catLimitsObj)
            root.put("categoryMergeRules", (categoryRulesSnapshot ?: categoryMergeRules.value).toJson())

            // savedAspects
            val aspectsArr = JSONArray()
            for (asp in savedAspects.value) {
                aspectsArr.put(asp)
            }
            root.put("savedAspects", aspectsArr)

            // discountShops
            val shopsArr = JSONArray()
            for (shop in discountShops.value) {
                val obj = JSONObject()
                obj.put("id", shop.id)
                obj.put("name", shop.name)
                obj.put("aspect", shop.aspect)
                obj.put("latitude", shop.latitude)
                obj.put("longitude", shop.longitude)
                obj.put("address", shop.address)
                obj.put("isUserCreated", shop.isUserCreated)
                obj.put("iconCategory", shop.iconCategory)
                val offersArr = JSONArray()
                for (off in shop.offers) {
                    val o = JSONObject()
                    o.put("accountId", off.accountId)
                    o.put("discountRate", off.discountRate)
                    o.put("promoDescription", off.promoDescription)
                    off.validUntil?.let { o.put("validUntil", it) }
                    offersArr.put(o)
                }
                obj.put("offers", offersArr)
                shopsArr.put(obj)
            }
            root.put("discountShops", shopsArr)

            // notificationTemplates
            val templatesArr = JSONArray()
            for (tmpl in notificationTemplates.value) {
                templatesArr.put(tmpl.toJson())
            }
            root.put("notificationTemplates", templatesArr)

            val jsonString = root.toString()
            val file = File(ctx.filesDir, DATA_FILE_NAME)
            val atomicFile = android.util.AtomicFile(file)
            var fos: FileOutputStream? = null
            try {
                fos = atomicFile.startWrite()
                fos.write(jsonString.toByteArray(Charsets.UTF_8))
                atomicFile.finishWrite(fos)
                transactionRevisions = revisions
                persistedTransactions = currentTransactions
                transactionDeletions = deletions
            } catch (e: Exception) {
                if (fos != null) {
                    atomicFile.failWrite(fos)
                }
                android.util.Log.e("InMemoryDatabase", "Failed to write data to disk", e)
                if (throwOnFailure) throw e
            }
        } catch (e: Exception) {
            android.util.Log.e("InMemoryDatabase", "Failed to serialize data for disk", e)
            if (throwOnFailure) throw e
        }
    }

    internal fun snapshotForBackup(): JSONObject = synchronized(diskIoLock) {
        persistToDisk(throwOnFailure = true)
        val context = checkNotNull(appContext) { "Storage is not initialized" }
        JSONObject(String(android.util.AtomicFile(File(context.filesDir, DATA_FILE_NAME)).readFully(), Charsets.UTF_8))
    }

    internal fun reloadAfterFullRestore(context: android.content.Context) = synchronized(diskIoLock) {
        accounts.value = emptyList()
        transactions.value = emptyList()
        persistedTransactions = emptyMap()
        transactionRevisions = emptyMap()
        transactionDeletions = emptyMap()
        budgets.value = emptyList()
        subscriptions.value = emptyList()
        budgetUpdatedAt.clear()
        subscriptionUpdatedAt.clear()
        subscriptionDeletions.clear()
        discountShops.value = emptyList()
        notificationTemplates.value = emptyList()
        categoryLimits.value = emptyMap()
        categoryMergeRules.value = CategoryMergeRules()
        savedAspects.value = emptyList()
        nextAccountId = 1L; nextTransactionId = 1L; nextSubscriptionId = 1L; nextDiscountShopId = 1L
        initialize(context)
    }

    internal fun applySyncedData(context: android.content.Context, newJson: JSONObject) = synchronized(diskIoLock) {
        // A sync must never rerun the historical balance migration on already corrected accounts.
        require(newJson.optBoolean("creditCardSourceTransfersReconciled", false)) {
            "Sync snapshot is missing its balance migration marker"
        }
        val file = File(context.filesDir, DATA_FILE_NAME)
        val atomicFile = android.util.AtomicFile(file)
        var fos: FileOutputStream? = null
        try {
            fos = atomicFile.startWrite()
            fos.write(newJson.toString().toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(fos)
        } catch (e: Exception) {
            if (fos != null) {
                atomicFile.failWrite(fos)
            }
            throw e
        }
        reloadAfterFullRestore(context)
    }

    private fun loadFromDisk(context: android.content.Context) {
        val file = File(context.filesDir, DATA_FILE_NAME)
        if (!file.exists()) return
        try {
            val atomicFile = android.util.AtomicFile(file)
            val bytes = atomicFile.readFully()
            val root = JSONObject(String(bytes, Charsets.UTF_8))

            categoryMergeRules.value = CategoryMergeRules.fromJson(root.optJSONObject("categoryMergeRules"))

            nextAccountId = root.optLong("nextAccountId", nextAccountId)
            nextTransactionId = root.optLong("nextTransactionId", nextTransactionId)
            nextSubscriptionId = root.optLong("nextSubscriptionId", nextSubscriptionId)
            nextDiscountShopId = root.optLong("nextDiscountShopId", nextDiscountShopId)

            // accounts
            if (root.has("accounts")) {
                val arr = root.getJSONArray("accounts")
                val list = mutableListOf<AccountEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeName = obj.optString("type", AccountType.CASH.name)
                    val type = runCatching { AccountType.valueOf(typeName) }.getOrDefault(AccountType.CASH)
                    list.add(
                        AccountEntity(
                            id = obj.getLong("id"),
                            name = obj.getString("name"),
                            nickname = if (obj.has("nickname") && !obj.isNull("nickname"))
                                obj.optString("nickname").takeIf { it.isNotBlank() } else null,
                            type = type,
                            balance = normalizeMoney(obj.getDouble("balance")),
                            icon = obj.optString("icon", "wallet"),
                            creditLimit = if (obj.has("creditLimit") && !obj.isNull("creditLimit")) obj.getDouble("creditLimit") else null,
                            billingDate = if (obj.has("billingDate") && !obj.isNull("billingDate")) obj.getInt("billingDate") else null,
                            paymentDate = if (obj.has("paymentDate") && !obj.isNull("paymentDate")) obj.getInt("paymentDate") else null,
                            paymentDeadline = if (obj.has("paymentDeadline") && !obj.isNull("paymentDeadline")) obj.getInt("paymentDeadline") else null,
                            cardTheme = if (obj.has("cardTheme") && !obj.isNull("cardTheme")) obj.getString("cardTheme") else null,
                            accentColorKey = if (obj.has("accentColorKey") && !obj.isNull("accentColorKey"))
                                obj.optString("accentColorKey").takeIf { it.isNotBlank() } else null,
                            cardLast4 = if (obj.has("cardLast4") && !obj.isNull("cardLast4")) obj.getString("cardLast4") else null,
                            cardProtocol = if (obj.has("cardProtocol") && !obj.isNull("cardProtocol")) obj.getString("cardProtocol") else null,
                            cardIssuer = if (obj.has("cardIssuer") && !obj.isNull("cardIssuer")) obj.getString("cardIssuer") else null,
                            cardPattern = if (obj.has("cardPattern") && !obj.isNull("cardPattern")) obj.getString("cardPattern") else null,
                            cardImageUri = if (obj.has("cardImageUri") && !obj.isNull("cardImageUri")) obj.getString("cardImageUri") else null,
                            customImageAspectRatio = obj.optString("customImageAspectRatio", "CARD"),
                            cardBgOffsetX = if (obj.has("cardBgOffsetX") && !obj.isNull("cardBgOffsetX")) obj.getDouble("cardBgOffsetX").toFloat() else 0f,
                            cardBgOffsetY = if (obj.has("cardBgOffsetY") && !obj.isNull("cardBgOffsetY")) obj.getDouble("cardBgOffsetY").toFloat() else 0f,
                            cardBgScale = if (obj.has("cardBgScale") && !obj.isNull("cardBgScale")) obj.getDouble("cardBgScale").toFloat() else 1f,
                            minSpendThreshold = if (obj.has("minSpendThreshold") && !obj.isNull("minSpendThreshold")) obj.getDouble("minSpendThreshold") else null,
                            linkedAppPackage = if (obj.has("linkedAppPackage") && !obj.isNull("linkedAppPackage")) obj.getString("linkedAppPackage") else null,
                            notificationAliases = if (obj.has("notificationAliases") && !obj.isNull("notificationAliases"))
                                obj.optString("notificationAliases").takeIf { it.isNotBlank() } else null
                        )
                    )
                }
                accounts.value = list
                if (list.isNotEmpty()) {
                    val maxId = list.maxOf { it.id }
                    if (maxId >= nextAccountId) nextAccountId = maxId + 1
                }
            }

            // transactions
            transactionDeletions = TransactionSyncMetadata.deletions(root)
            if (root.has("transactions")) {
                val arr = root.getJSONArray("transactions")
                val list = mutableListOf<TransactionEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        TransactionEntity(
                            id = obj.getLong("id"),
                            amount = obj.getDouble("amount"),
                            isUnlinkedReimbursement = obj.optBoolean("isUnlinkedReimbursement", false),
                            reimbursementOf = if (obj.has("reimbursementOf") && !obj.isNull("reimbursementOf")) obj.getLong("reimbursementOf") else null,
                            category = obj.getString("category"),
                            timestamp = obj.getLong("timestamp"),
                            accountId = obj.getLong("accountId"),
                            toAccountId = if (obj.has("toAccountId") && !obj.isNull("toAccountId")) obj.getLong("toAccountId") else null,
                            sourceWasCreditCard = if (obj.has("sourceWasCreditCard") && !obj.isNull("sourceWasCreditCard")) obj.getBoolean("sourceWasCreditCard") else null,
                            destinationWasCreditCard = if (obj.has("destinationWasCreditCard") && !obj.isNull("destinationWasCreditCard")) obj.getBoolean("destinationWasCreditCard") else null,
                            isExcludedFromDailyBudget = obj.optBoolean("isExcludedFromDailyBudget", false),
                            isBalanceAdjustment = obj.optBoolean("isBalanceAdjustment", false),
                            balanceAdjustmentDelta = if (obj.has("balanceAdjustmentDelta") && !obj.isNull("balanceAdjustmentDelta")) obj.getDouble("balanceAdjustmentDelta") else null,
                            description = obj.optString("description", ""),
                            customIcon = com.example.vibefinance.data.entity.ExpenseIcon.normalize(obj.optString("customIcon").takeIf { it.isNotBlank() }),
                            installmentNumber = if (obj.has("installmentNumber") && !obj.isNull("installmentNumber")) obj.getInt("installmentNumber") else null,
                            totalInstallments = if (obj.has("totalInstallments") && !obj.isNull("totalInstallments")) obj.getInt("totalInstallments") else null,
                            groupId = if (obj.has("groupId") && !obj.isNull("groupId")) obj.getString("groupId") else null,
                            latitude = if (obj.has("latitude") && !obj.isNull("latitude")) obj.getDouble("latitude") else null,
                            longitude = if (obj.has("longitude") && !obj.isNull("longitude")) obj.getDouble("longitude") else null,
                            locationName = if (obj.has("locationName") && !obj.isNull("locationName")) obj.getString("locationName") else null,
                            startLatitude = if (obj.has("startLatitude") && !obj.isNull("startLatitude")) obj.getDouble("startLatitude") else null,
                            startLongitude = if (obj.has("startLongitude") && !obj.isNull("startLongitude")) obj.getDouble("startLongitude") else null,
                            startLocationName = if (obj.has("startLocationName") && !obj.isNull("startLocationName")) obj.getString("startLocationName") else null,
                            statementCycleOffset = obj.opt("statementCycleOffset")?.toString()?.toIntOrNull()?.takeIf {
                                it in com.example.vibefinance.util.CreditCardCycleCalculator.VALID_OFFSET_RANGE && it != 0
                            },
                            notificationPackage = if (obj.has("notificationPackage") && !obj.isNull("notificationPackage")) obj.getString("notificationPackage") else null,
                            notificationTitle = if (obj.has("notificationTitle") && !obj.isNull("notificationTitle")) obj.getString("notificationTitle") else null,
                            notificationText = if (obj.has("notificationText") && !obj.isNull("notificationText")) obj.getString("notificationText") else null,
                            receiptImagePath = if (obj.has("receiptImagePath") && !obj.isNull("receiptImagePath")) obj.getString("receiptImagePath") else null,
                            aaSplitCount = if (obj.has("aaSplitCount") && !obj.isNull("aaSplitCount")) obj.optInt("aaSplitCount", 0).takeIf { it in 2..20 } else null,
                            aaTipPercent = obj.optInt("aaTipPercent", 0).coerceIn(0, 100),
                            aaParticipantNames = if (obj.has("aaParticipantNames") && !obj.isNull("aaParticipantNames")) obj.optString("aaParticipantNames").takeIf { it.isNotBlank() } else null,
                            aaUserShare = if (obj.has("aaUserShare") && !obj.isNull("aaUserShare")) obj.optDouble("aaUserShare", Double.NaN).takeIf { it.isFinite() && it >= 0.0 } else null
                        )
                    )
                }
                transactionRevisions = TransactionSyncMetadata.revisions(TransactionSyncMetadata.rows(arr))
                persistedTransactions = list.associateBy { it.id }
                transactions.value = list
                if (list.isNotEmpty()) {
                    val maxId = list.maxOf { it.id }
                    if (maxId >= nextTransactionId) nextTransactionId = maxId + 1
                }
            }

            // budgets
            if (root.has("budgets")) {
                val arr = root.getJSONArray("budgets")
                val list = mutableListOf<BudgetEntity>()
                budgetUpdatedAt.clear()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val rolloverStr = obj.optString("rolloverMode", RolloverMode.DISTRIBUTE_EVENLY.name)
                    val rollover = runCatching { RolloverMode.valueOf(rolloverStr) }.getOrDefault(RolloverMode.DISTRIBUTE_EVENLY)
                    val budgetId = obj.getString("id")
                    obj.optLong("updatedAt", 0L).takeIf { it > 0L }?.let { budgetUpdatedAt[budgetId] = it }
                    list.add(
                        BudgetEntity(
                            id = budgetId,
                            totalBudgetAmount = obj.getDouble("totalBudgetAmount"),
                            startDate = obj.getLong("startDate"),
                            endDate = obj.getLong("endDate"),
                            rolloverMode = rollover,
                            estimatedIncome = obj.optDouble("estimatedIncome", Double.NaN).takeIf { it.isFinite() && it >= 0.0 },
                            categoryBudgetsJson = obj.optString("categoryBudgetsJson", "{}")
                        )
                    )
                }
                budgets.value = list
            }

            subscriptionDeletions.clear()
            if (root.has("subscriptionDeletions")) {
                val deletionsObj = root.optJSONObject("subscriptionDeletions")
                if (deletionsObj != null) {
                    val keys = deletionsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val subId = key.toLongOrNull() ?: continue
                        val deletedAt = deletionsObj.optLong(key, 0L)
                        if (subId > 0L && deletedAt > 0L) {
                            subscriptionDeletions[subId] = deletedAt
                        }
                    }
                }
            }
            subscriptionDeletions.keys.maxOrNull()?.let { maxDeletedId ->
                if (maxDeletedId >= nextSubscriptionId) nextSubscriptionId = maxDeletedId + 1
            }

            // subscriptions
            if (root.has("subscriptions")) {
                val arr = root.getJSONArray("subscriptions")
                val list = mutableListOf<SubscriptionEntity>()
                subscriptionUpdatedAt.clear()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val subId = obj.getLong("id")
                    obj.optLong("updatedAt", 0L).takeIf { it > 0L }?.let { subscriptionUpdatedAt[subId] = it }
                    list.add(
                        SubscriptionEntity(
                            id = subId,
                            name = obj.getString("name"),
                            amount = obj.getDouble("amount"),
                            category = obj.getString("category"),
                            frequency = obj.optString("frequency", "Monthly"),
                            interval = obj.optInt("interval", 1),
                            nextPaymentDate = obj.getLong("nextPaymentDate"),
                            accountId = obj.getLong("accountId"),
                            isPaid = obj.optBoolean("isPaid", false),
                            lastPaidDate = if (obj.has("lastPaidDate") && !obj.isNull("lastPaidDate")) obj.getLong("lastPaidDate") else null,
                            isAutoPaid = obj.optBoolean("isAutoPaid", true),
                            iconPackageName = obj.optString("iconPackageName", "").takeIf { it.isNotBlank() && !obj.isNull("iconPackageName") },
                            billingChannel = obj.optString("billingChannel", "").takeIf { it.isNotBlank() && !obj.isNull("billingChannel") },
                            billingChannelCustom = obj.optString("billingChannelCustom", "").takeIf { it.isNotBlank() && !obj.isNull("billingChannelCustom") }
                        )
                    )
                }
                subscriptions.value = list
                if (list.isNotEmpty()) {
                    val maxId = list.maxOf { it.id }
                    if (maxId >= nextSubscriptionId) nextSubscriptionId = maxId + 1
                }
            }

            // categoryLimits
            if (root.has("categoryLimits")) {
                val obj = root.getJSONObject("categoryLimits")
                val map = mutableMapOf<String, Double>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = obj.getDouble(k)
                }
                categoryLimits.value = map
            }

            // savedAspects
            if (root.has("savedAspects")) {
                val arr = root.getJSONArray("savedAspects")
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    list.add(arr.getString(i))
                }
                savedAspects.value = list
            }

            // discountShops
            if (root.has("discountShops")) {
                val arr = root.getJSONArray("discountShops")
                val list = mutableListOf<DiscountShop>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val offersList = mutableListOf<ShopDiscountOffer>()
                    if (obj.has("offers")) {
                        val offArr = obj.getJSONArray("offers")
                        for (j in 0 until offArr.length()) {
                            val o = offArr.getJSONObject(j)
                            offersList.add(
                                ShopDiscountOffer(
                                    accountId = o.getLong("accountId"),
                                    discountRate = o.getDouble("discountRate"),
                                    promoDescription = o.optString("promoDescription", ""),
                                    validUntil = if (o.has("validUntil") && !o.isNull("validUntil")) o.getString("validUntil") else null
                                )
                            )
                        }
                    }
                    list.add(
                        DiscountShop(
                            id = obj.getLong("id"),
                            name = obj.getString("name"),
                            aspect = obj.getString("aspect"),
                            latitude = obj.getDouble("latitude"),
                            longitude = obj.getDouble("longitude"),
                            address = obj.optString("address", ""),
                            offers = offersList,
                            isUserCreated = obj.optBoolean("isUserCreated", false),
                            iconCategory = obj.optString("iconCategory", obj.optString("aspect", ""))
                        )
                    )
                }
                discountShops.value = list
                if (list.isNotEmpty()) {
                    val maxId = list.maxOf { it.id }
                    if (maxId >= nextDiscountShopId) nextDiscountShopId = maxId + 1
                }
            }

            // notificationTemplates
            if (root.has("notificationTemplates")) {
                val arr = root.getJSONArray("notificationTemplates")
                val list = mutableListOf<NotificationTemplate>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    NotificationTemplate.fromJson(obj)?.let { list.add(it) }
                }
                notificationTemplates.value = list
            }

            if (!root.optBoolean("creditCardSourceTransfersReconciled", false)) {
                val sourceAccounts = accounts.value.associateBy { it.id }
                val corrections = transactions.value
                    .asSequence()
                    .filter { it.toAccountId != null && it.timestamp <= System.currentTimeMillis() }
                    .filter { sourceAccounts[it.accountId]?.type == AccountType.CC }
                    .groupBy { it.accountId }
                    .mapValues { (_, transfers) -> transfers.sumOf { 2.0 * it.amount } }
                if (corrections.isNotEmpty()) {
                    accounts.update { list ->
                        list.map { account ->
                            val correction = corrections[account.id]
                            if (correction != null) account.copy(balance = normalizeMoney(account.balance + correction)) else account
                        }
                    }
                }
                // Writing the marker also makes this correction idempotent on future launches.
                persistToDisk()
            }
        } catch (e: Exception) {
            android.util.Log.e("InMemoryDatabase", "Failed to load data from disk", e)
        }
    }

    /** Rounds a monetary Double to 2 decimal places and collapses IEEE-754 near-zero / -0.0 drift to 0.0. */
    internal fun normalizeMoney(value: Double): Double {
        if (!value.isFinite()) return value
        val rounded = java.math.BigDecimal.valueOf(value)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .toDouble()
        return if (rounded == 0.0) 0.0 else rounded
    }

    /** Formats a monetary Double for text-field editing without ever producing scientific notation (e.g. E-13). */
    internal fun formatEditableMoney(value: Double): String {
        val normalized = normalizeMoney(value)
        if (!normalized.isFinite()) return "0"
        val bd = java.math.BigDecimal.valueOf(normalized)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (bd.compareTo(java.math.BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
    }
}
