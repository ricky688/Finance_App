package com.example.vibefinance

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.vibefinance.data.DataSeeder
import com.example.vibefinance.data.repository.AccountRepository
import com.example.vibefinance.data.repository.BudgetRepository
import com.example.vibefinance.data.repository.TransactionRepository
import com.example.vibefinance.service.DeadlineCheckWorker
import com.example.vibefinance.theme.VibeFinanceTheme
import com.example.vibefinance.theme.ThemeMode
import com.example.vibefinance.ui.FinanceViewModel
import com.example.vibefinance.ui.main.MainScreen
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.vibefinance.data.IncomeReminderStore
import com.example.vibefinance.service.IncomeReminders
import com.example.vibefinance.service.CalendarCashflowNotification
import com.example.vibefinance.service.NotificationActionReceiver
import com.example.vibefinance.data.calendar.CalendarLinkStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.activity.compose.LocalActivityResultRegistryOwner
import com.example.vibefinance.ui.AppLanguage
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val motionScale = com.example.vibefinance.ui.preferences.AppMotionScale()
    private val privacy by lazy { com.example.vibefinance.ui.preferences.AppPrivacyController(this) {
        viewModel.dispatch(com.example.vibefinance.ui.FinanceIntent.SetAppLockEnabled(it))
    } }
    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
        com.example.vibefinance.util.VibeHaptics.enabled = prefs.getBoolean("haptic_feedback_enabled", true)
        com.example.vibefinance.util.VibeHaptics.strength = com.example.vibefinance.util.HapticStrength.fromStored(prefs.getString("haptic_strength", null))
        motionScale.update(this)
        privacy.syncWindowProtection()
    }
    private val animationObserver = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { motionScale.update(this@MainActivity) }
    }
    override fun onStart() {
        super.onStart()
        com.example.vibefinance.util.GoogleDriveSyncEngine.triggerAutoSync(this)
    }
    override fun onResume() {
        super.onResume()
        com.example.vibefinance.data.repository.BudgetRepository.refreshForCurrentDate()
        lifecycleScope.launch(Dispatchers.IO) {
            CalendarLinkStore.initialize(applicationContext)
            if (CalendarLinkStore.snapshot.value.enabled || CalendarCashflowNotification.dueItems.value.isNotEmpty()) {
                CalendarCashflowNotification.requestRefresh(applicationContext)
            }
            IncomeReminders.refresh(applicationContext)
        }
    }

    override fun onStop() {
        privacy.onBackground()
        super.onStop()
    }
    override fun onDestroy() {
        privacy.destroy()
        com.example.vibefinance.util.CoordinatedPreferences.get(this, "vibe_finance_prefs")
            .unregisterOnSharedPreferenceChangeListener(preferenceListener)
        contentResolver.unregisterContentObserver(animationObserver)
        super.onDestroy()
    }

    
    // Clean manual dependency injection bypassing local annotation processor issues
    private val viewModel: FinanceViewModel by lazy {
        val accountRepository = AccountRepository()
        val transactionRepository = TransactionRepository()
        val budgetRepository = BudgetRepository()
        val subscriptionRepository = com.example.vibefinance.data.repository.SubscriptionRepository(transactionRepository)
        val dataSeeder = DataSeeder(
            accountRepository = accountRepository,
            transactionRepository = transactionRepository,
            budgetRepository = budgetRepository,
            subscriptionRepository = subscriptionRepository
        )
        FinanceViewModel(
            accountRepository = accountRepository,
            transactionRepository = transactionRepository,
            budgetRepository = budgetRepository,
            subscriptionRepository = subscriptionRepository,
            dataSeeder = dataSeeder,
            application = application
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.vibefinance.data.InMemoryDatabase.initialize(this)
        com.example.vibefinance.util.GoogleDriveSyncEngine.initialize(this)

        // Request POST_NOTIFICATIONS and Location runtime permissions if not granted
        val neededPermissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                neededPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            neededPermissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            neededPermissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (neededPermissions.isNotEmpty()) {
            requestPermissions(neededPermissions.toTypedArray(), 101)
        }

        // Schedule CC payment deadlines background checks every 24 hours
        try {
            val workManager = WorkManager.getInstance(applicationContext)
            val checkRequest = PeriodicWorkRequestBuilder<DeadlineCheckWorker>(24, TimeUnit.HOURS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                "cc_deadline_check_work",
                ExistingPeriodicWorkPolicy.KEEP,
                checkRequest
            )
            // Schedule periodic investment quote sync every 4 hours when connected to network
            val quoteConstraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()
            val investmentSyncRequest = PeriodicWorkRequestBuilder<com.example.vibefinance.service.InvestmentQuoteSyncWorker>(
                4,
                TimeUnit.HOURS
            )
                .setConstraints(quoteConstraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                "investment_quote_sync_work",
                ExistingPeriodicWorkPolicy.KEEP,
                investmentSyncRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }

        motionScale.update(this)
        privacy.syncWindowProtection()
        val prefs = com.example.vibefinance.util.CoordinatedPreferences.get(this, "vibe_finance_prefs")
        com.example.vibefinance.util.VibeHaptics.enabled = prefs.getBoolean("haptic_feedback_enabled", true)
        com.example.vibefinance.util.VibeHaptics.strength = com.example.vibefinance.util.HapticStrength.fromStored(prefs.getString("haptic_strength", null))
        prefs.registerOnSharedPreferenceChangeListener(preferenceListener)
        contentResolver.registerContentObserver(android.provider.Settings.Global.getUriFor(
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE), false, animationObserver)
        handleIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val composeView = androidx.compose.ui.platform.ComposeView(this)
        composeView.setParentCompositionContext(composeView.createLifecycleAwareWindowRecomposer(
            coroutineContext = motionScale, lifecycle = lifecycle))
        setContentView(composeView)
        composeView.setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (state.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val context = LocalContext.current
            val deviceConfiguration = LocalConfiguration.current
            val systemLocales = android.content.res.Resources.getSystem().configuration.locales
            val currentLocale = remember(state.appLanguage, systemLocales, deviceConfiguration) {
                com.example.vibefinance.util.resolveAppLocale(state.appLanguage)
            }

            val baseConfig = LocalConfiguration.current
            val localizedConfig = remember(state.appLanguage, baseConfig, currentLocale) {
                android.content.res.Configuration(baseConfig).apply {
                    setLocale(currentLocale)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        setLocales(android.os.LocaleList(currentLocale, Locale.ENGLISH))
                    }
                    setLayoutDirection(currentLocale)
                }
            }

            val localizedContext = remember(context, localizedConfig) {
                object : android.content.ContextWrapper(this@MainActivity) {
                    private val configContext = this@MainActivity.createConfigurationContext(localizedConfig)
                    override fun getResources(): android.content.res.Resources = configContext.resources
                    override fun getAssets(): android.content.res.AssetManager = configContext.assets
                }
            }

            // Legacy formatters follow the chosen locale; System is resolved from Resources.getSystem().
            LaunchedEffect(currentLocale) {
                Locale.setDefault(currentLocale)
            }

            val hapticView = androidx.compose.ui.platform.LocalView.current
            val appHaptics = remember(hapticView) { com.example.vibefinance.util.VibeHaptics.composeFeedback(hapticView) }
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalHapticFeedback provides appHaptics,
                com.example.vibefinance.ui.preferences.LocalExperience provides
                    com.example.vibefinance.ui.preferences.ExperiencePreferences(state.hideAmounts, state.motionLevel, state.blurIntensity),
                com.example.vibefinance.ui.preferences.LocalAppLockAction provides privacy::changeEnabled,
                LocalConfiguration provides localizedConfig,
                LocalContext provides localizedContext,
                androidx.compose.ui.platform.LocalResources provides localizedContext.resources,
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
                androidx.compose.animation.Crossfade(
                    targetState = isDark,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 450,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    ),
                    label = "screenThemeCrossfade"
                ) { targetIsDark ->
                    VibeFinanceTheme(
                        darkTheme = targetIsDark,
                        dynamicColorEnabled = state.dynamicColorEnabled,
                        appearancePalette = state.appearancePalette,
                        appearanceContrast = state.appearanceContrast,
                        paletteStyle = state.paletteStyle,
                        paletteSeeds = state.paletteSeeds,
                        pureBlackDarkMode = state.pureBlackDarkMode,
                        iconShape = state.iconShape.shape,
                        randomIconShapes = state.iconShape == com.example.vibefinance.theme.IconShapeMode.RANDOM
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            if (privacy.locked) com.example.vibefinance.ui.preferences.PrivacyLockScreen(privacy)
                            else com.example.vibefinance.ui.components.MaterialYouAppLaunchOverlay(
                                enabled = state.launchAnimationEnabled && state.motionLevel == com.example.vibefinance.ui.preferences.MotionLevel.FULL
                            ) {
                                MainScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: android.content.Intent?) {
        if (intent?.action == NotificationActionReceiver.ACTION_OPEN_CALENDAR_CASHFLOW) {
            val key = intent.getStringExtra(NotificationActionReceiver.EXTRA_CALENDAR_OCCURRENCE_KEY)
            intent.removeExtra(NotificationActionReceiver.EXTRA_CALENDAR_OCCURRENCE_KEY)
            // Never use an intent-supplied amount, title or account. Only show a matching due event.
            if (key != null && key.length <= 64 && intent.data?.lastPathSegment == key) {
                viewModel.requestCalendarOccurrence(key)
                CalendarCashflowNotification.requestRefresh(applicationContext)
            }
            return
        }
        if (intent?.action == IncomeReminders.OPEN_ACTION) {
            val token = intent.getStringExtra(IncomeReminders.TOKEN)
            intent.removeExtra(IncomeReminders.TOKEN)
            if (token != null) lifecycleScope.launch {
                val accepted = withContext(Dispatchers.IO) {
                    try {
                        IncomeReminderStore.get(applicationContext).consumeNotification(token)
                    } catch (_: java.io.IOException) {
                        false
                    }
                }
                if (accepted) viewModel.requestIncomeReminder()
            }
        }
        val paymentId = intent?.getStringExtra(com.example.vibefinance.service.NotificationActionReceiver.EXTRA_EDIT_PAYMENT)
        if (com.example.vibefinance.service.PaymentLoggingNotification.isValidPaymentId(paymentId.orEmpty())) {
            viewModel.requestPaymentCategory(requireNotNull(paymentId))
            com.example.vibefinance.service.PaymentLoggingNotification.cancel(this, paymentId)
            intent?.removeExtra(com.example.vibefinance.service.NotificationActionReceiver.EXTRA_EDIT_PAYMENT)
        }
        val decidePaymentId = intent?.getStringExtra(com.example.vibefinance.service.NotificationActionReceiver.EXTRA_DECIDE_PAYMENT)
        if (decidePaymentId != null && com.example.vibefinance.service.PaymentLoggingNotification.isValidPaymentId(decidePaymentId)) {
            com.example.vibefinance.service.PaymentLoggingNotification.cancel(this, decidePaymentId)
            intent?.removeExtra(com.example.vibefinance.service.NotificationActionReceiver.EXTRA_DECIDE_PAYMENT)
        }
        val deepLinkTab = intent?.data?.takeIf { it.scheme == "vibefinance" && it.host == "open" }
            ?.pathSegments?.firstOrNull()
        val targetTabStr = intent?.getStringExtra("navigate_tab") ?: deepLinkTab
        if (targetTabStr != null) {
            val targetTab = when (targetTabStr.lowercase(Locale.US)) {
                "history" -> com.example.vibefinance.ui.main.TabItem.HISTORY
                "recurring" -> com.example.vibefinance.ui.main.TabItem.RECURRING
                "assets", "accounts" -> com.example.vibefinance.ui.main.TabItem.ACCOUNTS
                "home", "daily" -> com.example.vibefinance.ui.main.TabItem.HOME
                else -> null
            }
            if (targetTab != null) {
                viewModel.requestTab(targetTab)
            }
        }

        val testTitle = intent?.getStringExtra("test_notif_title")
        val testText = intent?.getStringExtra("test_notif_text")
        val testPkg = intent?.getStringExtra("test_notif_pkg")
        if (!testTitle.isNullOrBlank() && !testText.isNullOrBlank() && !testPkg.isNullOrBlank()) {
            lifecycleScope.launch {
                com.example.vibefinance.service.PaymentNotificationListener.processNotificationForTest(
                    this@MainActivity,
                    testTitle,
                    testText,
                    testPkg
                )
            }
        }
    }
}
