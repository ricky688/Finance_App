package com.example.vibefinance.wear

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.state.rc
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService
import androidx.glance.wear.WearWidgetBrush
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.WearWidgetDocument
import androidx.glance.wear.color
import androidx.glance.wear.core.ContainerInfo
import androidx.glance.wear.core.WearWidgetParams
import androidx.glance.wear.tooling.preview.RectangularAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.RoundAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.SquircleAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.WearWidgetPreview
import androidx.wear.compose.remote.material3.RemoteButton
import androidx.wear.compose.remote.material3.RemoteText
import com.example.vibefinance.wear.contract.BudgetStatus

internal data class BudgetWidgetDisplayModel(
    val header: String,
    val primaryText: String,
    val secondaryText: String,
    val actionLabel: String,
    val actionRoute: String?,
    val isOverspent: Boolean,
    val isReady: Boolean,
)

@AssociateWithGlanceWearWidget(BudgetGlanceWidget::class)
class BudgetGlanceWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = BudgetGlanceWidget()
}

class BudgetGlanceWidget : GlanceWearWidget() {

    override suspend fun provideWidgetData(
        context: Context,
        params: WearWidgetParams,
    ): WearWidgetData {
        val isLarge = params.containerType == ContainerInfo.CONTAINER_TYPE_LARGE
        val model = resolveDisplayModel(context)
        val bgColor = if (model.isOverspent) Color(0xFF281617) else Color(0xFF141815)
        return WearWidgetDocument(
            background = WearWidgetBrush.color(bgColor.rc)
        ) {
            BudgetGlanceWidgetContent(
                model = model,
                isLarge = isLarge,
            )
        }
    }

    companion object {
        internal fun resolveDisplayModel(context: Context): BudgetWidgetDisplayModel {
            val companion = CompanionCache(context).read()
            val legacy = BudgetCache(context).read()
            val compSnap = companion.snapshot
            val legacySnap = legacy.snapshot

            val status = compSnap?.status ?: legacySnap?.status
            val isExpired = if (compSnap != null) companion.expired else legacy.expired
            val dailyAmount = compSnap?.dailyAmount ?: legacySnap?.dailyAmount.orEmpty()
            val periodAmount = compSnap?.periodAmount ?: legacySnap?.periodAmount.orEmpty()
            val daysLeft = compSnap?.daysLeft ?: legacySnap?.daysLeft ?: 0
            val isOverspent = compSnap?.isOverspent ?: dailyAmount.startsWith("-")
            val pendingCount = compSnap?.pendingItems?.size ?: 0
            val canQuickLog = compSnap?.recentEnabled == true && compSnap.quickEntryAccounts.isNotEmpty()

            if (!isExpired && status == BudgetStatus.READY && dailyAmount.isNotBlank()) {
                val daysShort = context.getString(R.string.days_left_short, daysLeft)
                val header = "${context.getString(R.string.daily_title)} · $daysShort"
                val secondary = if (periodAmount.isNotBlank()) {
                    "${context.getString(R.string.period_title)} $periodAmount"
                } else {
                    context.getString(R.string.days_left, daysLeft)
                }
                val (actionLabel, actionRoute) = when {
                    pendingCount > 0 -> context.getString(R.string.tile_edge_pending, pendingCount) to BudgetTileService.ROUTE_PENDING
                    canQuickLog -> context.getString(R.string.tile_edge_log) to BudgetTileService.ROUTE_QUICK_ADD
                    else -> context.getString(R.string.tile_edge_open) to null
                }
                return BudgetWidgetDisplayModel(
                    header = header,
                    primaryText = dailyAmount,
                    secondaryText = secondary,
                    actionLabel = actionLabel,
                    actionRoute = actionRoute,
                    isOverspent = isOverspent,
                    isReady = true,
                )
            }

            val fallbackMsg = when {
                isExpired -> context.getString(R.string.tile_expired)
                status == BudgetStatus.HIDDEN -> context.getString(R.string.tile_hidden)
                status == BudgetStatus.NO_BUDGET -> context.getString(R.string.tile_no_budget)
                else -> context.getString(R.string.tile_open_phone)
            }
            return BudgetWidgetDisplayModel(
                header = context.getString(R.string.budget_title),
                primaryText = fallbackMsg,
                secondaryText = context.getString(R.string.complication_label),
                actionLabel = context.getString(R.string.tile_edge_open),
                actionRoute = null,
                isOverspent = false,
                isReady = false,
            )
        }
    }
}

@RemoteComposable
@Composable
internal fun BudgetGlanceWidgetContent(
    model: BudgetWidgetDisplayModel,
    isLarge: Boolean,
) {
    val openHomeAction = rememberPendingIntentAction { ctx ->
        val intent = Intent(ctx, BudgetActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        PendingIntent.getActivity(
            ctx,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
    val routeAction = rememberPendingIntentAction { ctx ->
        val intent = Intent(ctx, BudgetActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (model.actionRoute != null) {
                putExtra(BudgetTileService.EXTRA_WEAR_ROUTE, model.actionRoute)
            }
        }
        PendingIntent.getActivity(
            ctx,
            201 + (model.actionRoute?.hashCode() ?: 0),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    val primaryColor = if (model.isOverspent) Color(0xFFFFB4AB) else Color(0xFFB9F4CB)
    val onSurface = Color(0xFFE3E9E2)
    val onSurfaceVariant = Color(0xFFC1C9C0)

    RemoteBox(
        modifier = RemoteModifier
            .fillMaxSize()
            .clickable(openHomeAction),
        contentAlignment = RemoteAlignment.Center,
    ) {
        RemoteColumn(
            modifier = RemoteModifier
                .fillMaxSize()
                .padding(horizontal = if (isLarge) 14.rdp else 10.rdp, vertical = if (isLarge) 10.rdp else 6.rdp),
            verticalArrangement = RemoteArrangement.Center,
            horizontalAlignment = RemoteAlignment.CenterHorizontally,
        ) {
            RemoteText(
                text = model.header.rs,
                color = onSurfaceVariant.rc,
            )
            RemoteText(
                text = model.primaryText.rs,
                color = if (model.isReady) primaryColor.rc else onSurface.rc,
                modifier = RemoteModifier.padding(top = if (isLarge) 4.rdp else 2.rdp),
            )
            if (isLarge) {
                RemoteText(
                    text = model.secondaryText.rs,
                    color = onSurface.rc,
                    modifier = RemoteModifier.padding(top = 4.rdp, bottom = 8.rdp),
                )
                RemoteRow(
                    modifier = RemoteModifier.fillMaxWidth(),
                    horizontalArrangement = RemoteArrangement.Center,
                    verticalAlignment = RemoteAlignment.CenterVertically,
                ) {
                    RemoteButton(onClick = routeAction) {
                        RemoteText(text = model.actionLabel.rs)
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Squircle",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun BudgetGlanceWidgetSquirclePreview(
    @PreviewParameter(SquircleAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(BudgetGlanceWidget(), params)
}

@Preview(
    name = "Round",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun BudgetGlanceWidgetRoundPreview(
    @PreviewParameter(RoundAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(BudgetGlanceWidget(), params)
}

@Preview(
    name = "Widget Preview Asset",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun BudgetGlanceWidgetCatalogPreview(
    @PreviewParameter(RectangularAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(BudgetGlanceWidget(), params)
}
