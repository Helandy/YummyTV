package su.afk.yummy.tv.feature.messages.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.messages.model.MessageHistoryChangeType
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_deleted
import su.afk.yummy.tv.feature.messages.resources.messages_history_added
import su.afk.yummy.tv.feature.messages.resources.messages_history_changed
import su.afk.yummy.tv.feature.messages.resources.messages_history_edited
import su.afk.yummy.tv.feature.messages.resources.messages_history_restored
@Composable
internal fun MessageHistoryChangeType.label(): String = stringResource(
    when (this) {
        MessageHistoryChangeType.ADD -> Res.string.messages_history_added
        MessageHistoryChangeType.DELETE -> Res.string.messages_deleted
        MessageHistoryChangeType.EDIT -> Res.string.messages_history_edited
        MessageHistoryChangeType.RESTORE -> Res.string.messages_history_restored
        MessageHistoryChangeType.UNKNOWN -> Res.string.messages_history_changed
    },
)
