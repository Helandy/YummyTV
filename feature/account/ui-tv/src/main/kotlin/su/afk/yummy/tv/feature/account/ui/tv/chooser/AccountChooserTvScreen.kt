@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.chooser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.ui.tv.chooser.view.AccountChoiceCard
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountRemoveConfirmDialog
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_add_viewer
import su.afk.yummy.tv.feature.account.resources.account_continue_as_guest
import su.afk.yummy.tv.feature.account.resources.account_manage_viewers
import su.afk.yummy.tv.feature.account.resources.account_manage_viewers_done
import su.afk.yummy.tv.feature.account.resources.account_switch_failed
import su.afk.yummy.tv.feature.account.resources.account_switch_retry
import su.afk.yummy.tv.feature.account.resources.account_tv_startup_picker_hint
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountBusyOverlay
import su.afk.yummy.tv.feature.account.ui.tv.R as TvAccountR

@Suppress("UNUSED_PARAMETER")
@Composable
fun AccountChooserTvScreen(
    state: AccountChooserState.State,
    effect: Flow<AccountChooserState.Effect>,
    onEvent: (Event) -> Unit,
) {
    var managing by remember { mutableStateOf(false) }
    var pendingRemoval by remember { mutableStateOf<YaniAccount?>(null) }
    if (state.accounts.isEmpty() && managing) managing = false

    val handleBack: () -> Unit = {
        if (!state.busy) {
            if (managing) managing = false else onEvent(Event.Back)
        }
    }
    // Пока идёт вход/удаление (state.busy), Back перехватывается и игнорируется, чтобы не уйти с экрана.
    BackHandler(enabled = true, onBack = handleBack)
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val selectedIndex = state.accounts.indexOfFirst { it.id == state.activeUserId }.coerceAtLeast(0)
    val selectedId = state.accounts.getOrNull(selectedIndex)?.id
    LaunchedEffect(selectedId, state.busy) {
        if (!state.busy) {
            if (selectedId != null) listState.scrollToItem(selectedIndex)
            requestFocusUntilTimeout(focus)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .tvBackKeyForwarding()
            .onPreviewKeyEvent {
                if (it.key != Key.Escape) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown) handleBack()
                true
            },
    ) {
        Image(
            painter = painterResource(TvAccountR.drawable.bg_account_chooser),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.55f to Color.Black.copy(alpha = 0.78f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            if (state.accounts.isNotEmpty()) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                ) {
                    items(state.accounts, key = { it.id }) { account ->
                        AccountChoiceCard(
                            account = account,
                            enabled = !state.busy,
                            selected = account.id == state.activeUserId,
                            managing = managing,
                            onClick = {
                                if (managing) {
                                    pendingRemoval = account
                                } else {
                                    onEvent(Event.Select(account.id))
                                }
                            },
                            modifier = Modifier
                                .testTag("tv_account_profile_${account.id}")
                                .then(if (account.id == selectedId) Modifier.focusRequester(focus) else Modifier),
                        )
                    }
                }
            }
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
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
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
                        .then(if (selectedId == null) Modifier.focusRequester(focus) else Modifier),
                )
                if (state.accounts.isNotEmpty()) {
                    AccountAction(
                        label = stringResource(
                            if (managing) Res.string.account_manage_viewers_done else Res.string.account_manage_viewers,
                        ),
                        enabled = !state.busy,
                        labelMaxLines = 2,
                        onClick = { managing = !managing },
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

        if (state.busy) {
            AccountBusyOverlay()
        }
    }

    pendingRemoval?.let { account ->
        AccountRemoveConfirmDialog(
            nickname = account.nickname,
            isTelevision = true,
            onConfirm = {
                pendingRemoval = null
                onEvent(Event.RemoveAccount(account.id))
            },
            onDismiss = { pendingRemoval = null },
        )
    }
}
