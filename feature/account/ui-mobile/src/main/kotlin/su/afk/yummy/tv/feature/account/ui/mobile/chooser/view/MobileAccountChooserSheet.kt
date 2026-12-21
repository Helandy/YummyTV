package su.afk.yummy.tv.feature.account.ui.mobile.chooser.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountRemoveConfirmDialog
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AddAccountSignInScope
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_add_viewer
import su.afk.yummy.tv.feature.account.resources.account_continue_as_guest
import su.afk.yummy.tv.feature.account.resources.account_mobile_switch_account
import su.afk.yummy.tv.feature.account.resources.account_reauthenticate_viewer
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer
import su.afk.yummy.tv.feature.account.resources.account_switch_failed
import su.afk.yummy.tv.feature.account.resources.account_switch_retry
import su.afk.yummy.tv.core.designsystem.R as CoreR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobileAccountChooserSheet(
    state: AccountChooserState.State,
    onEvent: (Event) -> Unit,
    parent: ViewModelStoreOwner,
) {
    var pendingRemoval by remember { mutableStateOf<YaniAccount?>(null) }

    BaseBottomSheet(
        onDismissRequest = { onEvent(Event.DismissChooser) },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = if (state.phase == Phase.SIGN_IN) {
            null
        } else {
            stringResource(Res.string.account_mobile_switch_account)
        },
        verticalArrangement = Arrangement.spacedBy(10.dp),
        scrollableContent = true,
    ) {
        if (state.busy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape),
            )
        }

        if (state.phase == Phase.SIGN_IN) {
            AddAccountSignInScope(
                chooserState = state,
                parentOwner = parent,
                onSignInCompleted = { onEvent(Event.SignInCompleted) },
            ) { loginState, effect, onLoginEvent, rejected ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.accounts.isNotEmpty()) {
                        IconButton(
                            onClick = { onEvent(Event.Back) },
                            enabled = !state.busy,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = androidStringResource(CoreR.string.common_back),
                            )
                        }
                    }
                    Text(
                        text = if (rejected == null) {
                            stringResource(Res.string.account_add_viewer)
                        } else {
                            stringResource(Res.string.account_reauthenticate_viewer, rejected.nickname)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rejected != null) {
                    TextButton(
                        onClick = { pendingRemoval = rejected },
                        enabled = !state.busy,
                        modifier = Modifier.testTag("mobile_account_remove_rejected"),
                    ) {
                        Text(
                            text = stringResource(Res.string.account_remove_viewer),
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
                Spacer(modifier = Modifier.imePadding())
            }
        } else {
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.account_switch_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    state.errorDetails?.let { details ->
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 3,
                        )
                    }
                }
            }

            val retry = state.failed && state.accounts.isEmpty()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onEvent(if (retry) Event.OpenChooser else Event.AddAccount) },
                    enabled = !state.busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mobile_account_add"),
                ) {
                    Icon(
                        imageVector = if (retry) Icons.Default.Refresh else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(if (retry) Res.string.account_switch_retry else Res.string.account_add_viewer))
                }

                if (state.activeUserId == 0 && (state.accounts.isNotEmpty() || state.failed)) {
                    TextButton(
                        onClick = { onEvent(Event.DismissChooser) },
                        enabled = !state.busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mobile_account_guest"),
                    ) {
                        Text(stringResource(Res.string.account_continue_as_guest))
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
