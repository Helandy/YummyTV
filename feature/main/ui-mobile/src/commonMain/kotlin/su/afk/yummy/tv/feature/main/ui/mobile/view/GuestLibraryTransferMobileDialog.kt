package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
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

/** Диалог переноса локальных гостевых данных в аккаунт на Android Mobile и iOS. */
@Composable
internal fun GuestLibraryTransferMobileDialog(
    prompt: GuestLibraryTransferPromptUi?,
    ready: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (prompt == null || !ready) return

    KeepGuestTransferScreenOnEffect(keepScreenOn = prompt.isTransferring)

    Dialog(
        onDismissRequest = { if (!prompt.isTransferring) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !prompt.isTransferring,
            dismissOnClickOutside = !prompt.isTransferring,
        ),
    ) {
        Surface(
            modifier = Modifier.tvBackKeyForwarding(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.main_guest_transfer_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.main_guest_transfer_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (prompt.libraryCount > 0) {
                        Text(
                            text = stringResource(Res.string.main_guest_transfer_library_count, prompt.libraryCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (prompt.continueWatchingCount > 0) {
                        Text(
                            text = stringResource(
                                Res.string.main_guest_transfer_continue_count,
                                prompt.continueWatchingCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (prompt.watchLaterCount > 0) {
                        Text(
                            text = stringResource(
                                Res.string.main_guest_transfer_watch_later_count,
                                prompt.watchLaterCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (prompt.isTransferring) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = if (prompt.totalCount > 0) {
                                stringResource(
                                    Res.string.main_guest_transfer_progress,
                                    prompt.processedCount,
                                    prompt.totalCount,
                                )
                            } else {
                                stringResource(Res.string.main_guest_transfer_in_progress)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                prompt.errorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = onConfirm,
                    enabled = !prompt.isTransferring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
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
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !prompt.isTransferring,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.main_guest_transfer_skip))
                }
            }
        }
    }
}
