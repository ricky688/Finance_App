@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.example.vibefinance.ui.accounts

import com.example.vibefinance.ui.components.quoteSpin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.R
import com.example.vibefinance.data.currency.ExchangeRateRepository
import com.example.vibefinance.data.investment.InvestmentAssetClass
import com.example.vibefinance.data.investment.InvestmentHolding
import com.example.vibefinance.data.investment.InvestmentHoldingsStore
import com.example.vibefinance.data.investment.InvestmentQuote
import com.example.vibefinance.data.investment.InvestmentQuoteRepository
import com.example.vibefinance.data.investment.InvestmentSymbolSuggestion
import com.example.vibefinance.data.investment.QuoteProviderId
import com.example.vibefinance.data.investment.SymbolNormalizer
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.AppSwitch
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.settings.SettingsSectionContainer
import com.example.vibefinance.util.InvestmentValuationEngine
import com.example.vibefinance.util.VibeHaptics
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Mandatory disclaimer shown whenever the user enables investment quote syncing
 * or Google Finance notification interception.
 */
@Composable
internal fun InvestmentDisclaimerDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.GppMaybe,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.inv_disclaimer_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.inv_disclaimer_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            CompletePressButton(
                onClick = onAccept,
                shapes = AppButtonDefaults.shapes(),
                modifier = Modifier.testTag("InvestmentDisclaimerAcceptButton")
            ) {
                Text(stringResource(R.string.inv_disclaimer_accept))
            }
        },
        dismissButton = {
            CompletePressTextButton(
                onClick = onDismiss,
                shapes = AppButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

/**
 * Separate toggle card placed inside Notification Interception Settings.
 * Enabling it automatically tracks Google Finance stock price alerts from the Google App
 * without requiring the user to select Google App in the payment app selector.
 */
@Composable
internal fun GoogleFinanceInterceptionToggleCard(
    openNotificationAccess: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(context) { InvestmentHoldingsStore.initialize(context) }
    val settings by InvestmentHoldingsStore.settings.collectAsStateWithLifecycle()
    var showDisclaimer by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.inv_gf_intercept_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.inv_gf_intercept_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AppSwitch(
                    checked = settings.googleFinanceInterceptionEnabled,
                    modifier = Modifier.testTag("GoogleFinanceInterceptSwitch"),
                    onCheckedChange = { checked ->
                        VibeHaptics.lightTick(view)
                        if (!checked) {
                            InvestmentHoldingsStore.setGoogleFinanceInterceptionEnabled(false)
                        } else {
                            val isGranted = NotificationManagerCompat.getEnabledListenerPackages(context)
                                .contains(context.packageName)
                            if (!isGranted) {
                                openNotificationAccess()
                            } else {
                                showDisclaimer = true
                            }
                        }
                    }
                )
            }
        }
    }

    if (showDisclaimer) {
        InvestmentDisclaimerDialog(
            onAccept = {
                InvestmentHoldingsStore.acceptDisclaimer()
                InvestmentHoldingsStore.setGoogleFinanceInterceptionEnabled(true)
                showDisclaimer = false
            },
            onDismiss = { showDisclaimer = false }
        )
    }
}

/**
 * Settings section for configuring Investment Quote API (keyless Stooq/CoinGecko default + optional BYOK).
 */
@Composable
internal fun InvestmentQuoteSettingsSection(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    LaunchedEffect(context) { InvestmentHoldingsStore.initialize(context) }
    val settings by InvestmentHoldingsStore.settings.collectAsStateWithLifecycle()
    var showDisclaimer by remember { mutableStateOf(false) }
    var twelveDataInput by remember { mutableStateOf(InvestmentHoldingsStore.getApiKey(QuoteProviderId.TWELVE_DATA).orEmpty()) }
    var finnhubInput by remember { mutableStateOf(InvestmentHoldingsStore.getApiKey(QuoteProviderId.FINNHUB).orEmpty()) }

    SettingsSectionContainer(
        title = stringResource(R.string.inv_settings_title),
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        expanded = expanded,
        onToggle = onToggle,
        contentHorizontalPadding = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(if (minimalMotion) snap() else VibeMotion.defaultSpatial()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.inv_settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.inv_settings_enable_quotes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                AppSwitch(
                    checked = settings.quoteSyncEnabled,
                    modifier = Modifier.testTag("InvestmentQuoteSyncSwitch"),
                    onCheckedChange = { checked ->
                        VibeHaptics.lightTick(view)
                        if (checked) {
                            showDisclaimer = true
                        } else {
                            InvestmentHoldingsStore.setQuoteSyncEnabled(false)
                        }
                    }
                )
            }

            AnimatedVisibility(visible = settings.quoteSyncEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.inv_provider_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            QuoteProviderId.YAHOO_FINANCE to stringResource(R.string.inv_provider_yahoo),
                            QuoteProviderId.TWELVE_DATA to stringResource(R.string.inv_provider_twelve_data),
                            QuoteProviderId.FINNHUB to stringResource(R.string.inv_provider_finnhub),
                        ).forEach { (id, label) ->
                            FilterChip(
                                selected = settings.preferredEquityProvider == id,
                                onClick = {
                                    VibeHaptics.lightTick(view)
                                    InvestmentHoldingsStore.setPreferredEquityProvider(id)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.inv_crypto_keyless_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (settings.preferredEquityProvider == QuoteProviderId.TWELVE_DATA) {
                        OutlinedTextField(
                            value = twelveDataInput,
                            onValueChange = {
                                twelveDataInput = it
                                InvestmentHoldingsStore.saveApiKey(QuoteProviderId.TWELVE_DATA, it)
                            },
                            label = { Text(stringResource(R.string.inv_byok_twelve_data_label)) },
                            placeholder = { Text(stringResource(R.string.inv_byok_placeholder)) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (settings.preferredEquityProvider == QuoteProviderId.FINNHUB) {
                        OutlinedTextField(
                            value = finnhubInput,
                            onValueChange = {
                                finnhubInput = it
                                InvestmentHoldingsStore.saveApiKey(QuoteProviderId.FINNHUB, it)
                            },
                            label = { Text(stringResource(R.string.inv_byok_finnhub_label)) },
                            placeholder = { Text(stringResource(R.string.inv_byok_placeholder)) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDisclaimer) {
        InvestmentDisclaimerDialog(
            onAccept = {
                InvestmentHoldingsStore.acceptDisclaimer()
                InvestmentHoldingsStore.setQuoteSyncEnabled(true)
                showDisclaimer = false
            },
            onDismiss = { showDisclaimer = false }
        )
    }
}

/**
 * Computes the implied unit price when the user enters both current market value (e.g. 8370)
 * and total quantity (e.g. 100) -> 83.70.
 */
internal fun computeImpliedUnitPrice(marketValue: Double?, quantity: Double?): Double? {
    if (marketValue == null || quantity == null) return null
    if (!marketValue.isFinite() || !quantity.isFinite() || marketValue <= 0.0 || quantity <= 0.0) return null
    val unit = marketValue / quantity
    return unit.takeIf { it.isFinite() && it > 0.0 }
}

/**
 * Interactive Investment Holdings linker shown inside AssetEditorScreen when AccountType.INVESTMENT is selected.
 * Provides live symbol suggestions (HKEX / US / ETF / Crypto), live quote previews, and valuation sync.
 */
@Composable
internal fun AssetEditorInvestmentHoldingsSection(
    accountId: Long,
    holdings: List<InvestmentHolding>,
    onHoldingsChange: (List<InvestmentHolding>) -> Unit,
    onApplyValuationToBalance: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL

    LaunchedEffect(context) { InvestmentHoldingsStore.initialize(context) }
    val repo = remember(context) { InvestmentQuoteRepository.getInstance(context) }
    val fxRepo = remember(context) { ExchangeRateRepository(File(context.cacheDir, "exchange_rates")) }
    val liveQuotes by repo.liveQuotes.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(SymbolNormalizer.filterLocalSuggestions("")) }
    var searching by remember { mutableStateOf(false) }
    var selectedSuggestion by remember { mutableStateOf<InvestmentSymbolSuggestion?>(null) }
    var quantityText by remember { mutableStateOf("") }
    var marketValueText by remember { mutableStateOf("") }
    var avgCostText by remember { mutableStateOf("") }
    var usdToHkdRate by remember { mutableStateOf(7.8) }
    var refreshingAll by remember { mutableStateOf(false) }

    // Fetch USD -> HKD rate once via existing ExchangeRateRepository for accurate valuation.
    LaunchedEffect(Unit) {
        val fx = fxRepo.load("USD", forceRefresh = false)
        fx.quote?.rateToHkd?.let { usdToHkdRate = it }
    }

    // Debounced live suggestions combining curated HKEX/US/ETF/Crypto catalog + remote search.
    LaunchedEffect(query) {
        suggestions = SymbolNormalizer.filterLocalSuggestions(query)
        if (query.trim().length >= 2) {
            searching = true
            delay(280L)
            suggestions = repo.searchLiveSuggestions(query)
            searching = false
        } else {
            searching = false
        }
    }

    // Refresh quotes for all current holdings whenever the 15-min cache TTL expires.
    LaunchedEffect(holdings) {
        holdings.forEach { h ->
            repo.loadQuote(h.canonicalSymbol, h.assetClass, forceRefresh = false)
        }
    }

    val valuations = remember(holdings, liveQuotes, usdToHkdRate) {
        holdings.map { h ->
            val q = liveQuotes[h.canonicalSymbol.uppercase(Locale.ROOT)] ?: repo.getCachedQuote(h.canonicalSymbol)
            val fx = if ((q?.quoteCurrency ?: h.manualCurrency).equals("HKD", ignoreCase = true)) 1.0 else usdToHkdRate
            InvestmentValuationEngine.evaluate(h, q, fxRateToHkd = fx)
        }
    }
    val totalMarketHkd = remember(valuations) { InvestmentValuationEngine.sumMarketValueHkd(valuations) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(if (minimalMotion) snap() else VibeMotion.defaultSpatial())
            .testTag("AssetEditorInvestmentSection"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.inv_editor_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (holdings.isNotEmpty()) {
                    IconButton(
                        enabled = !refreshingAll,
                        onClick = {
                            VibeHaptics.lightTick(view)
                            refreshingAll = true
                            scope.launch {
                                try {
                                    holdings.forEach { h ->
                                        repo.loadQuote(h.canonicalSymbol, h.assetClass, forceRefresh = true)
                                    }
                                } finally {
                                    refreshingAll = false
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.inv_refresh_quotes),
                            modifier = Modifier.size(18.dp).quoteSpin(refreshingAll)
                        )
                    }
                }
            }

            if (refreshingAll || searching) {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    amplitude = if (minimalMotion) 0f else 1f
                )
            }

            // Friendly step-by-step input guide (e.g., current market value 8370 & quantity 100)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth().testTag("InvestmentInputGuideCard")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.inv_guide_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.inv_guide_body),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    selectedSuggestion = null
                },
                label = { Text(stringResource(R.string.inv_editor_search_label)) },
                placeholder = { Text(stringResource(R.string.inv_editor_search_placeholder)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("InvestmentSymbolSearchInput")
            )

            // Live Suggestions dropdown list
            if (selectedSuggestion == null && suggestions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    suggestions.take(5).forEach { suggestion ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    VibeHaptics.lightTick(view)
                                    selectedSuggestion = suggestion
                                    query = suggestion.canonicalSymbol
                                    scope.launch {
                                        repo.loadQuote(suggestion.canonicalSymbol, suggestion.assetClass, forceRefresh = false)
                                    }
                                }
                                .testTag("InvestmentSuggestion_${suggestion.canonicalSymbol}"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = suggestion.canonicalSymbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = suggestion.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = assetClassBadgeLabel(suggestion.assetClass),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quantity & Add Row when a symbol is selected or typed
            val activeCandidate = selectedSuggestion ?: query.trim().takeIf { it.isNotBlank() }?.let { raw ->
                val (norm, cls) = SymbolNormalizer.normalize(raw)
                InvestmentSymbolSuggestion(norm, norm, cls, SymbolNormalizer.defaultCurrencyFor(norm, cls))
            }
            if (activeCandidate != null) {
                val previewQuote = liveQuotes[activeCandidate.canonicalSymbol.uppercase(Locale.ROOT)]
                if (previewQuote != null) {
                    Text(
                        text = stringResource(
                            R.string.inv_live_price_preview,
                            activeCandidate.canonicalSymbol,
                            previewQuote.quoteCurrency,
                            String.format(Locale.US, "%,.2f", previewQuote.unitPrice),
                            providerDisplayLabel(previewQuote.provider)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                val parsedQty = quantityText.toDoubleOrNull()
                val parsedMarketValue = marketValueText.toDoubleOrNull()
                val impliedUnitPrice = computeImpliedUnitPrice(parsedMarketValue, parsedQty)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = marketValueText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) marketValueText = it },
                        label = { Text(stringResource(R.string.inv_market_value_optional)) },
                        placeholder = { Text("8370") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("InvestmentMarketValueInput")
                    )
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,6}$"))) quantityText = it },
                        label = { Text(stringResource(R.string.inv_quantity_label)) },
                        placeholder = { Text("100") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("InvestmentQuantityInput")
                    )
                }
                if (impliedUnitPrice != null) {
                    Text(
                        text = stringResource(
                            R.string.inv_implied_unit_price,
                            activeCandidate.quoteCurrency,
                            String.format(Locale.US, "%,.4f", impliedUnitPrice)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedTextField(
                    value = avgCostText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,4}$"))) avgCostText = it },
                    label = { Text(stringResource(R.string.inv_avg_cost_optional)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                CompletePressFilledTonalButton(
                    enabled = parsedQty != null && parsedQty.isFinite() && parsedQty > 0.0,
                    shapes = AppButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().testTag("AddInvestmentHoldingButton"),
                    onClick = {
                        val qty = parsedQty ?: return@CompletePressFilledTonalButton
                        VibeHaptics.selection(view)
                        val newHolding = InvestmentHolding(
                            accountId = accountId,
                            canonicalSymbol = activeCandidate.canonicalSymbol,
                            displayName = activeCandidate.displayName,
                            assetClass = activeCandidate.assetClass,
                            quantity = qty,
                            averageCost = avgCostText.toDoubleOrNull()?.takeIf { it > 0.0 },
                            manualUnitPrice = impliedUnitPrice,
                            manualCurrency = activeCandidate.quoteCurrency,
                        )
                        val updated = holdings.filterNot {
                            it.canonicalSymbol.equals(newHolding.canonicalSymbol, ignoreCase = true)
                        } + newHolding
                        onHoldingsChange(updated)
                        query = ""
                        selectedSuggestion = null
                        quantityText = ""
                        marketValueText = ""
                        avgCostText = ""
                        scope.launch {
                            repo.loadQuote(newHolding.canonicalSymbol, newHolding.assetClass, forceRefresh = false)
                        }
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.inv_add_holding_button, activeCandidate.canonicalSymbol))
                }
            }

            // Linked Holdings Summary List
            if (valuations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    valuations.forEach { v ->
                        val q = v.quote
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${v.holding.canonicalSymbol} · ${String.format(Locale.US, "%s", v.holding.quantity)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val priceDesc = if (q != null) {
                                        "${q.quoteCurrency} ${String.format(Locale.US, "%,.2f", q.unitPrice)} (${providerDisplayLabel(q.provider)})"
                                    } else {
                                        stringResource(R.string.inv_quote_pending)
                                    }
                                    Text(
                                        text = "$priceDesc · ≈ HK$ ${String.format(Locale.US, "%,.2f", v.marketValueInHkd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        VibeHaptics.lightTick(view)
                                        onHoldingsChange(holdings.filterNot { it.id == v.holding.id })
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.btn_delete),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (totalMarketHkd > 0.0) {
                        CompletePressTextButton(
                            onClick = {
                                VibeHaptics.selection(view)
                                onApplyValuationToBalance(totalMarketHkd)
                            },
                            shapes = AppButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.inv_apply_valuation_to_balance,
                                    String.format(Locale.US, "%,.2f", totalMarketHkd)
                                )
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.inv_disclaimer_short_footer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun assetClassBadgeLabel(assetClass: InvestmentAssetClass): String = when (assetClass) {
    InvestmentAssetClass.HK_EQUITY -> stringResource(R.string.inv_class_hk)
    InvestmentAssetClass.US_EQUITY -> stringResource(R.string.inv_class_us)
    InvestmentAssetClass.ETF -> stringResource(R.string.inv_class_etf)
    InvestmentAssetClass.CRYPTO -> stringResource(R.string.inv_class_crypto)
    InvestmentAssetClass.MANUAL -> stringResource(R.string.inv_class_manual)
}

@Composable
private fun providerDisplayLabel(provider: QuoteProviderId): String = when (provider) {
    QuoteProviderId.YAHOO_FINANCE -> "Yahoo Finance"
    QuoteProviderId.STOOQ_EOD -> "Stooq EOD"
    QuoteProviderId.COINGECKO -> "CoinGecko"
    QuoteProviderId.BINANCE_PUBLIC -> "Binance"
    QuoteProviderId.TWELVE_DATA -> "Twelve Data"
    QuoteProviderId.FINNHUB -> "Finnhub"
    QuoteProviderId.GOOGLE_FINANCE_NOTIFICATION -> "Google Finance"
    QuoteProviderId.MANUAL -> stringResource(R.string.inv_class_manual)
}
