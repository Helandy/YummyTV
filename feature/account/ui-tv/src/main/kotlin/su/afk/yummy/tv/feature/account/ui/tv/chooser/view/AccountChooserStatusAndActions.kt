@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.chooser.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_add_viewer
import su.afk.yummy.tv.feature.account.resources.account_continue_as_guest
import su.afk.yummy.tv.feature.account.resources.account_manage_viewers
import su.afk.yummy.tv.feature.account.resources.account_manage_viewers_done
import su.afk.yummy.tv.feature.account.resources.account_switch_failed
import su.afk.yummy.tv.feature.account.resources.account_switch_retry
import su.afk.yummy.tv.feature.account.resources.account_tv_startup_picker_hint
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction

@Composable
internal fun AccountChooserStatusAndActions(
    state: AccountChooserState.State,
    managing: Boolean,
    hasSelectedAccount: Boolean,
    fallbackFocusRequester: FocusRequester,
    onToggleManaging: () -> Unit,
    onEvent: (Event) -> Unit,
) {
    if (state.showTvStartupPickerHint) {
        Text(
            text = stringResource(Res.string.account_tv_startup_picker_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 600.dp),
        )
    }
    if (state.failed) {
        Text(stringResource(Res.string.account_switch_failed), color = MaterialTheme.colorScheme.error)
        state.errorDetails?.let { details ->
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }
    }
    val retry = state.failed && state.accounts.isEmpty()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, androidx.compose.ui.Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountAction(
            label = stringResource(if (retry) Res.string.account_switch_retry else Res.string.account_add_viewer),
            enabled = !state.busy,
            labelMaxLines = 2,
            onClick = { onEvent(if (retry) Event.OpenChooser else Event.AddAccount) },
            modifier = Modifier
                .widthIn(max = 320.dp)
                .testTag("tv_account_add")
                .then(if (!hasSelectedAccount) Modifier.focusRequester(fallbackFocusRequester) else Modifier),
        )
        if (state.accounts.isNotEmpty()) {
            AccountAction(
                label = stringResource(
                    if (managing) Res.string.account_manage_viewers_done else Res.string.account_manage_viewers,
                ),
                enabled = !state.busy,
                labelMaxLines = 2,
                onClick = onToggleManaging,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .testTag("tv_account_manage"),
            )
        }
        if (state.activeUserId == 0 && (state.accounts.isNotEmpty() || state.failed)) {
            AccountAction(
                label = stringResource(Res.string.account_continue_as_guest),
                enabled = !state.busy,
                labelMaxLines = 2,
                onClick = { onEvent(Event.DismissChooser) },
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .testTag("tv_account_guest"),
            )
        }
    }
}
