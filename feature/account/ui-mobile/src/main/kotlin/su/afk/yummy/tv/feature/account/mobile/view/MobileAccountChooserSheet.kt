package su.afk.yummy.tv.feature.account.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.common.chooser.AccountRemoveConfirmDialog
import su.afk.yummy.tv.feature.account.common.chooser.AddAccountSignInScope
import su.afk.yummy.tv.feature.account.presentation.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobileAccountChooserSheet(
    state: AccountChooserState.State,
    onEvent: (Event) -> Unit,
    parent: ViewModelStoreOwner,
) {
    var pendingRemoval by remember { mutableStateOf<YaniAccount?>(null) }

    ModalBottomSheet(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = { onEvent(Event.DismissChooser) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.phase == Phase.SIGN_IN) {
                AddAccountSignInScope(
                    chooserState = state,
                    parentOwner = parent,
                    onSignInCompleted = { onEvent(Event.SignInCompleted) },
                ) { loginState, effect, onLoginEvent, rejected ->
                    Text(
                        text = if (rejected == null) {
                            stringResource(R.string.account_add_viewer)
                        } else {
                            stringResource(R.string.account_reauthenticate_viewer, rejected.nickname)
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (rejected != null) {
                        TextButton(
                            onClick = { pendingRemoval = rejected },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("mobile_account_remove_rejected"),
                        ) {
                            Text(
                                text = stringResource(R.string.account_remove_viewer),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    MobileAccountAddForm(
                        state = loginState,
                        effect = effect,
                        onEvent = { event ->
                            if (event == AccountState.Event.PasswordResetSelected ||
                                event == AccountState.Event.RegistrationSelected
                            ) {
                                onEvent(Event.DismissChooser)
                            }
                            onLoginEvent(event)
                        },
                    )
                }
            } else {
                Text(stringResource(R.string.account_mobile_switch_account), style = MaterialTheme.typography.titleLarge)
                state.accounts.forEach { account ->
                    key(account.id) {
                        MobileAccountChoiceRow(
                            account = account,
                            selected = account.id == state.activeUserId,
                            enabled = !state.busy,
                            onClick = { onEvent(Event.Select(account.id)) },
                            onRemove = { pendingRemoval = account },
                        )
                    }
                }
                if (state.failed) {
                    Text(stringResource(R.string.account_switch_failed), color = MaterialTheme.colorScheme.error)
                    state.errorDetails?.let { details ->
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                        )
                    }
                }
                val retry = state.failed && state.accounts.isEmpty()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onEvent(if (retry) Event.OpenChooser else Event.AddAccount) },
                        enabled = !state.busy,
                        modifier = Modifier.testTag("mobile_account_add"),
                    ) {
                        Text(stringResource(if (retry) R.string.account_switch_retry else R.string.account_add_viewer))
                    }
                    if (state.activeUserId == 0 && (state.accounts.isNotEmpty() || state.failed)) {
                        TextButton(
                            onClick = { onEvent(Event.DismissChooser) },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("mobile_account_guest"),
                        ) {
                            Text(stringResource(R.string.account_continue_as_guest))
                        }
                    }
                }
            }
        }
    }

    pendingRemoval?.let { account ->
        AccountRemoveConfirmDialog(
            nickname = account.nickname,
            isTelevision = false,
            onConfirm = {
                pendingRemoval = null
                onEvent(Event.RemoveAccount(account.id))
            },
            onDismiss = { pendingRemoval = null },
        )
    }
}
