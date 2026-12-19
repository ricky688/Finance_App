package com.example.vibefinance.ui.recurring

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.vibefinance.ui.main.AdaptiveRecordScene

private const val NEW_SUBSCRIPTION = -1L

@Composable
internal fun AdaptiveRecurringScene(
    selectedId: Long?,
    isEditing: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    listContent: @Composable () -> Unit,
    dualListContent: (@Composable () -> Unit)? = null,
    hasActiveDialog: Boolean = false,
    placeholderContent: @Composable () -> Unit,
    detailContent: @Composable (Long?) -> Unit
) {
    AdaptiveRecordScene(
        selectedId = selectedId ?: NEW_SUBSCRIPTION.takeIf { isEditing },
        onClose = onClose,
        modifier = modifier,
        listContent = listContent,
        dualListContent = dualListContent,
        hasActiveDialog = hasActiveDialog,
        instantDetail = isEditing,
        placeholderContent = {
            Box(Modifier.fillMaxSize().testTag("RecurringDetailPlaceholder")) { placeholderContent() }
        },
    ) { id ->
        Box(Modifier.fillMaxSize().testTag("RecurringDetailPane")) {
            detailContent(id.takeUnless { it == NEW_SUBSCRIPTION })
        }
    }
}
