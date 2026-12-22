@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.settings

import com.example.vibefinance.ui.components.ReminderBell
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.R
import com.example.vibefinance.data.IncomeReminderKey
import com.example.vibefinance.data.IncomeReminderRule
import com.example.vibefinance.data.IncomeReminderState
import com.example.vibefinance.data.IncomeReminderStore
import com.example.vibefinance.service.IncomeReminders
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppSwitch
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.VibeTimePickerDialog
import com.example.vibefinance.ui.main.getCategoryDisplayNameFromResources
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.IncomeReminderPatterns
import com.example.vibefinance.util.VibeHaptics
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun IncomeReminderSettings(expanded: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { IncomeReminderStore.get(context) }
    val state by store.state.collectAsStateWithLifecycle()
    var notificationsAllowed by remember { mutableStateOf(IncomeReminders.notificationsAllowed(context)) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(context) {
        today = LocalDate.now()
        notificationsAllowed = IncomeReminders.notificationsAllowed(context)
        onPauseOrDispose {}
    }
    var editing by remember { mutableStateOf<IncomeReminderRule?>(null) }
    var bellTrigger by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun save(haptic: Boolean = true, ring: Boolean = false, change: (IncomeReminderState) -> IncomeReminderState) {
        if (haptic) VibeHaptics.selection(view)
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { IncomeReminders.saveSettings(context.applicationContext, change) }
                if (ring) bellTrigger++
                failed = false
            } catch (_: java.io.IOException) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    val title = stringResource(R.string.income_reminder_title)
    SettingsSectionContainer(title, Icons.Filled.Notifications, expanded, onToggle, contentHorizontalPadding = 16.dp,
        headerIcon = { ReminderBell(bellTrigger) }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.income_reminder_opt_in), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                AppSwitch(checked = state.enabled, enabled = !busy,
                    modifier = Modifier.semantics { contentDescription = title },
                    onCheckedChange = { enabled -> save(haptic = false, ring = enabled) { IncomeReminderState(enabled = enabled) } })
            }
            AnimatedVisibility(
                visible = state.enabled,
                enter = if (minimal) androidx.compose.animation.EnterTransition.None else fadeIn(VibeMotion.fastEffects()),
                exit = if (minimal) androidx.compose.animation.ExitTransition.None else fadeOut(VibeMotion.fastEffects())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val confirmed = state.rules.filter { it.decision == IncomeReminderRule.Decision.CONFIRMED }
                    val suggestions = remember(state, today) { IncomeReminderPatterns.suggestions(state, today) }
                    if (confirmed.isEmpty() && suggestions.isEmpty()) {
                        val days = state.samples.asSequence().map { it.day }.distinct()
                            .count { it >= today.minusDays(179) && it <= today }
                        Text(stringResource(R.string.income_reminder_learning, days), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!notificationsAllowed) {
                        Text(stringResource(R.string.income_reminder_notifications_off), style = MaterialTheme.typography.bodyMedium)
                        CompletePressTextButton(onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= 26) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            context.startActivity(intent)
                        }) { Text(stringResource(R.string.income_reminder_notification_settings)) }
                    }
                    (confirmed + suggestions).forEach { rule ->
                        androidx.compose.runtime.key(rule.key) {
                            val isSuggested = rule.decision == IncomeReminderRule.Decision.SUGGESTED
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ruleLabel(rule), style = MaterialTheme.typography.titleSmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        CompletePressTextButton(onClick = { editing = rule }, enabled = !busy) {
                                            Text(stringResource(if (isSuggested) R.string.income_reminder_review else R.string.income_reminder_edit))
                                        }
                                        CompletePressTextButton(onClick = {
                                            save { current -> current.withRule(rule.copy(decision = IncomeReminderRule.Decision.HIDDEN)) }
                                        }, enabled = !busy) {
                                            Text(stringResource(if (isSuggested) R.string.income_reminder_skip else R.string.income_reminder_remove))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.samples.isNotEmpty() || state.rules.isNotEmpty()) {
                        CompletePressTextButton(onClick = { save { IncomeReminderState(enabled = it.enabled) } }, enabled = !busy) {
                            Text(stringResource(R.string.income_reminder_clear))
                        }
                    }
                }
            }
            if (failed) Text(stringResource(R.string.income_reminder_save_error), color = MaterialTheme.colorScheme.error)
        }
        editing?.let { rule ->
            ReminderTimeDialog(rule, onDismiss = { editing = null }, onConfirm = { updated ->
                editing = null
                save { current -> current.withRule(updated) }
            })
        }
    }
}

private fun IncomeReminderState.withRule(rule: IncomeReminderRule): IncomeReminderState =
    if (!enabled) this else copy(rules = rules.filterNot { it.key == rule.key } + rule, notificationToken = null)

@Composable
private fun ruleLabel(rule: IncomeReminderRule): String {
    val context = LocalContext.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val pattern = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val time = rule.time.format(DateTimeFormatter.ofPattern(pattern, locale))
    return when (val key = rule.key) {
        is IncomeReminderKey.Weekly -> stringResource(R.string.income_reminder_weekly,
            key.weekday.getDisplayName(TextStyle.FULL, locale), time)
        is IncomeReminderKey.Monthly -> {
            val category = getCategoryDisplayNameFromResources(context.resources, key.category)
            val date = rule.monthDay?.let { stringResource(R.string.income_reminder_month_day, it) }
                ?: stringResource(R.string.income_reminder_month_end)
            stringResource(R.string.income_reminder_monthly, category, date, time)
        }
    }
}

@Composable
private fun ReminderTimeDialog(rule: IncomeReminderRule, onDismiss: () -> Unit, onConfirm: (IncomeReminderRule) -> Unit) {
    val context = LocalContext.current
    val time = rememberTimePickerState(rule.time.hour, rule.time.minute,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context))
    val monthly = rule.key is IncomeReminderKey.Monthly
    var monthEnd by remember { mutableStateOf(rule.monthDay == null) }
    var monthDay by remember { mutableStateOf((rule.monthDay ?: 1).toString()) }
    val validDay = monthDay.toIntOrNull()?.takeIf { it in 1..31 }
    VibeTimePickerDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.income_reminder_edit),
        dismissButton = { CompletePressTextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) } },
        confirmButton = {
            CompletePressTextButton(enabled = time.isInputValid && (!monthly || monthEnd || validDay != null),
                onClick = {
                    onConfirm(rule.copy(time = LocalTime.of(time.hour, time.minute),
                        decision = IncomeReminderRule.Decision.CONFIRMED,
                        monthDay = validDay.takeIf { monthly && !monthEnd }))
                }) { Text(stringResource(R.string.btn_confirm)) }
        }
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (monthly) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    val label = stringResource(R.string.income_reminder_month_end)
                    Text(label, Modifier.weight(1f))
                    AppSwitch(checked = monthEnd, onCheckedChange = { monthEnd = it },
                        modifier = Modifier.semantics { contentDescription = label })
                }
                if (!monthEnd) OutlinedTextField(value = monthDay,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) monthDay = it },
                    label = { Text(stringResource(R.string.income_reminder_day_field)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = validDay == null, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            TimeInput(time)
        }
    }
}
