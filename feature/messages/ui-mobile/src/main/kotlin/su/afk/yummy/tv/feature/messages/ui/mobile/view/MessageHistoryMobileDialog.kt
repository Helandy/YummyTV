package su.afk.yummy.tv.feature.messages.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.domain.messages.model.MessageHistoryEntry
import su.afk.yummy.tv.feature.messages.ui.mobile.utils.formatMessageDate
import su.afk.yummy.tv.feature.messages.ui.mobile.utils.label
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_history_empty
import su.afk.yummy.tv.feature.messages.resources.messages_history_error
import su.afk.yummy.tv.feature.messages.resources.messages_history_new_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_old_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_title
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
@Composable
internal fun MessageHistoryMobileDialog(
    entries: List<MessageHistoryEntry>,
    isLoading: Boolean,
    hasError: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.messages_history_title)) },
        confirmText = androidStringResource(CoreR.string.common_close),
        onConfirm = onDismiss,
        scrollableContent = false,
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 480.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isLoading -> YummyLoadingIndicator()
                    hasError -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(Res.string.messages_history_error))
                        TextButton(onClick = onRetry) { Text(androidStringResource(CoreR.string.common_retry)) }
                    }

                    entries.isEmpty() -> Text(stringResource(Res.string.messages_history_empty))
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(entries) { index, entry ->
                            MessageHistoryRow(entry)
                            if (index < entries.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun MessageHistoryRow(entry: MessageHistoryEntry) {
    val context = LocalContext.current
    val unknownUser = stringResource(Res.string.messages_unknown_user, entry.userId)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = entry.changeType.label(),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = buildString {
                append(entry.nickname.ifBlank { unknownUser })
                if (entry.dateSeconds > 0) {
                    append(" · ")
                    append(entry.dateSeconds.formatMessageDate(context))
                }
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (entry.oldText.isNotBlank()) {
            Text(stringResource(Res.string.messages_history_old_text, entry.oldText))
        }
        if (entry.newText.isNotBlank()) {
            Text(stringResource(Res.string.messages_history_new_text, entry.newText))
        }
    }
}
