package su.afk.yummy.tv.feature.main.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.main.model.GuestLibraryTransferPromptUi
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_confirm
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_continue_count
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_in_progress
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_library_count
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_message
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_progress
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_retry
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_skip
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_title
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_watch_later_count

/** TV-диалог переноса локальных гостевых данных в авторизованный аккаунт. */
@Composable
internal fun GuestLibraryTransferTvDialog(
    prompt: GuestLibraryTransferPromptUi?,
    ready: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (prompt == null || !ready) return

    val confirmFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requestFocusUntilTimeout(confirmFocusRequester) }

    if (prompt.isTransferring) {
        val hostView = LocalView.current
        DisposableEffect(hostView) {
            val wasKeepingScreenOn = hostView.keepScreenOn
            hostView.keepScreenOn = true
            onDispose { hostView.keepScreenOn = wasKeepingScreenOn }
        }
    }

    TvAlertDialog(
        onDismissRequest = { if (!prompt.isTransferring) onDismiss() },
        title = { Text(stringResource(Res.string.main_guest_transfer_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.main_guest_transfer_message))
                if (prompt.libraryCount > 0) {
                    Text(
                        text = stringResource(Res.string.main_guest_transfer_library_count, prompt.libraryCount),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (prompt.continueWatchingCount > 0) {
                    Text(
                        text = stringResource(
                            Res.string.main_guest_transfer_continue_count,
                            prompt.continueWatchingCount,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (prompt.watchLaterCount > 0) {
                    Text(
                        text = stringResource(
                            Res.string.main_guest_transfer_watch_later_count,
                            prompt.watchLaterCount,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (prompt.isTransferring) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            if (prompt.totalCount > 0) {
                                stringResource(
                                    Res.string.main_guest_transfer_progress,
                                    prompt.processedCount,
                                    prompt.totalCount,
                                )
                            } else {
                                stringResource(Res.string.main_guest_transfer_in_progress)
                            },
                        )
                    }
                }
                prompt.errorMessage?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        buttons = {
            TvDialogButton(
                onClick = onConfirm,
                enabled = !prompt.isTransferring,
                modifier = Modifier.focusRequester(confirmFocusRequester),
            ) {
                Text(
                    stringResource(
                        if (prompt.errorMessage != null) {
                            Res.string.main_guest_transfer_retry
                        } else {
                            Res.string.main_guest_transfer_confirm
                        },
                    ),
                )
            }
            TvDialogButton(
                onClick = onDismiss,
                enabled = !prompt.isTransferring,
            ) {
                Text(stringResource(Res.string.main_guest_transfer_skip))
            }
        },
    )
}
