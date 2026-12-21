package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.resources.*
import su.afk.yummy.tv.domain.account.model.YaniAccount

@Composable
internal fun AccountSwitcher(state: AccountChooserState.State, send: (Event) -> Unit) {
    var pending by remember { mutableStateOf<YaniAccount?>(null) }
    if (state.phase == Phase.OPEN && state.accounts.isNotEmpty()) {
        TextButton(onClick = { send(Event.OpenChooser) }, modifier = Modifier.testTag("chooseViewer")) {
            Text(stringResource(Res.string.account_switch_viewer))
        }
    }
    if (state.phase == Phase.CHOOSE) {
        if (state.failed) Text(stringResource(Res.string.account_switch_failed))
        state.accounts.forEach { account ->
            Row {
                TextButton(onClick = { send(Event.Select(account.id)) }, enabled = !state.busy, modifier = Modifier.testTag("selectViewer_${account.id}")) {
                    Text(account.nickname + if (account.id == state.activeUserId) " ✓" else "")
                }
                TextButton(onClick = { pending = account }, enabled = !state.busy, modifier = Modifier.testTag("removeViewer_${account.id}")) {
                    Text(stringResource(Res.string.account_remove_viewer))
                }
            }
        }
        TextButton(onClick = { send(Event.AddAccount) }, enabled = !state.busy, modifier = Modifier.testTag("addViewer")) {
            Text(stringResource(Res.string.account_add_viewer))
        }
    }
    if (state.phase == Phase.SIGN_IN || state.phase == Phase.CHOOSE) {
        TextButton(onClick = { send(Event.Back) }, modifier = Modifier.testTag("closeViewerPicker")) {
            Text(stringResource(Res.string.account_remove_viewer_cancel))
        }
    }
    pending?.let { account ->
        AlertDialog(
            onDismissRequest = { pending = null },
            text = { Text(stringResource(Res.string.account_remove_viewer_confirm_message, account.nickname)) },
            confirmButton = {
                TextButton(onClick = { pending = null; send(Event.RemoveAccount(account.id)) }, modifier = Modifier.testTag("confirmRemoveViewer")) {
                    Text(stringResource(Res.string.account_remove_viewer_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }, modifier = Modifier.testTag("cancelRemoveViewer")) {
                    Text(stringResource(Res.string.account_remove_viewer_cancel))
                }
            },
        )
    }
}
