package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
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

/** Desktop-диалог переноса локальных гостевых данных в авторизованный аккаунт. */
@Composable
internal fun GuestLibraryTransferDesktopDialog(
    prompt: GuestLibraryTransferPromptUi?,
    ready: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (prompt == null || !ready) return

    Dialog(
        onDismissRequest = { if (!prompt.isTransferring) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !prompt.isTransferring,
            dismissOnClickOutside = !prompt.isTransferring,
        ),
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 380.dp, max = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.main_guest_transfer_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.main_guest_transfer_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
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
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !prompt.isTransferring,
                    ) {
                        Text(stringResource(Res.string.main_guest_transfer_skip))
                    }
                    DesktopPrimaryPill(
                        text = stringResource(
                            if (prompt.errorMessage != null) {
                                Res.string.main_guest_transfer_retry
                            } else {
                                Res.string.main_guest_transfer_confirm
                            },
                        ),
                        onClick = onConfirm,
                        enabled = !prompt.isTransferring,
                        height = 40.dp,
                    )
                }
            }
        }
    }
}
