package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_add_viewer
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_cancel
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_action
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_message
import su.afk.yummy.tv.feature.account.resources.account_switch_failed
import su.afk.yummy.tv.feature.account.resources.account_switch_viewer

@Composable
internal fun AccountSwitcher(
    state: AccountChooserState.State,
    send: (Event) -> Unit,
) {
    var pending by remember { mutableStateOf<YaniAccount?>(null) }
    if (state.phase == Phase.OPEN && state.accounts.isNotEmpty()) {
        DesktopTonalPill(
            text = stringResource(Res.string.account_switch_viewer),
            icon = DesktopIcons.Users,
            onClick = { send(Event.OpenChooser) },
            height = 38.dp,
            modifier = Modifier.testTag("chooseViewer"),
        )
    }
    if (state.phase == Phase.CHOOSE) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.failed) {
                    Text(
                        text = stringResource(Res.string.account_switch_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                state.accounts.forEach { account ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DesktopTonalPill(
                            text = account.nickname + if (account.id == state.activeUserId) " ✓" else "",
                            icon = DesktopIcons.Account,
                            enabled = !state.busy,
                            onClick = { send(Event.Select(account.id)) },
                            height = 36.dp,
                            modifier = Modifier.testTag("selectViewer_${account.id}"),
                        )
                        TextButton(
                            onClick = { pending = account },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("removeViewer_${account.id}"),
                        ) {
                            Text(
                                text = stringResource(Res.string.account_remove_viewer),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DesktopTonalPill(
                        text = stringResource(Res.string.account_add_viewer),
                        enabled = !state.busy,
                        onClick = { send(Event.AddAccount) },
                        height = 36.dp,
                        modifier = Modifier.testTag("addViewer"),
                    )
                    TextButton(
                        onClick = { send(Event.Back) },
                        modifier = Modifier.testTag("closeViewerPicker"),
                    ) {
                        Text(stringResource(Res.string.account_remove_viewer_cancel))
                    }
                }
            }
        }
    } else if (state.phase == Phase.SIGN_IN) {
        TextButton(
            onClick = { send(Event.Back) },
            modifier = Modifier.testTag("closeViewerPicker"),
        ) {
            Text(stringResource(Res.string.account_remove_viewer_cancel))
        }
    }
    pending?.let { account ->
        AlertDialog(
            onDismissRequest = { pending = null },
            text = { Text(stringResource(Res.string.account_remove_viewer_confirm_message, account.nickname)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        send(Event.RemoveAccount(account.id))
                    },
                    modifier = Modifier.testTag("confirmRemoveViewer"),
                ) {
                    Text(
                        text = stringResource(Res.string.account_remove_viewer_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pending = null },
                    modifier = Modifier.testTag("cancelRemoveViewer"),
                ) {
                    Text(stringResource(Res.string.account_remove_viewer_cancel))
                }
            },
        )
    }
}
