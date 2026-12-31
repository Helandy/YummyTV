package su.afk.yummy.tv.feature.library.ui.desktop.transfer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_guest
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_signed_in
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_confirm
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_continue
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_message
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_save
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_cancelled_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_select_file
import su.afk.yummy.tv.feature.library.resources.library_transfer_subtitle
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.view.ListTransferExportSection
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.view.ListTransferImportSection
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun ListTransferDesktopScreen(
    state: ListTransferState.State,
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    var noticePath by remember { mutableStateOf<String?>(null) }
    val importPickerTitle = stringResource(Res.string.library_transfer_select_file)
    val exportPickerTitle = stringResource(Res.string.library_transfer_export_save)
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                ListTransferState.Effect.OpenImportFilePicker -> {
                    DesktopFileDialog.pickFileUri(importPickerTitle)?.let {
                        onEvent(ListTransferState.Event.ImportFileSelected(it))
                    }
                }

                is ListTransferState.Effect.OpenExportFileSaver -> {
                    val uri = DesktopFileDialog.pickSaveFileUri(exportPickerTitle, action.fileName)
                    if (uri == null) {
                        onEvent(ListTransferState.Event.ExportDestinationCancelled)
                    } else {
                        onEvent(ListTransferState.Event.ExportDestinationSelected(uri))
                    }
                }

                is ListTransferState.Effect.ShareExportFile -> runCatching {
                    DesktopFileDialog.shareFile(action.uriString)
                }.onFailure { onEvent(ListTransferState.Event.ExportSaverUnavailable) }

                is ListTransferState.Effect.ShowExportSavedToast -> noticePath = action.savedPath
            }
        }
    }
    if (state.showExitImportDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(ListTransferState.Event.DismissExitImportDialog) },
            title = { Text(stringResource(Res.string.library_transfer_import_cancelled_title)) },
            text = { Text(stringResource(Res.string.library_transfer_exit_import_message)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ListTransferState.Event.ConfirmExitImportClicked) }) {
                    Text(stringResource(Res.string.library_transfer_exit_import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ListTransferState.Event.DismissExitImportDialog) }) {
                    Text(stringResource(Res.string.library_transfer_exit_import_continue))
                }
            },
        )
    }
    BaseDesktopScreen(
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(DesktopRes.string.desktop_back),
                    onClick = { onEvent(ListTransferState.Event.BackClicked) },
                    size = 42.dp,
                    modifier = Modifier.testTag("listTransferBack"),
                )
                Text(
                    text = stringResource(Res.string.library_transfer_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(Res.string.library_transfer_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(
                    if (state.isSignedIn) {
                        Res.string.library_transfer_account_signed_in
                    } else {
                        Res.string.library_transfer_account_guest
                    },
                ),
            )
            ListTransferImportSection(state = state, onEvent = onEvent)
            ListTransferExportSection(state = state, noticePath = noticePath, onEvent = onEvent)
        }
    }
}
