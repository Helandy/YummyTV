package su.afk.yummy.tv.feature.library.ui.mobile.transfer.view

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.getString
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_saved_path
import su.afk.yummy.tv.feature.library.resources.library_transfer_file_saved_toast
import su.afk.yummy.tv.feature.library.transfer.ListTransferState

@Composable
internal actual fun ListTransferMobileEffects(
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    effect.collectAsEffect { item ->
        when (item) {
            ListTransferState.Effect.OpenImportFilePicker ->
                onEvent(ListTransferState.Event.ImportPickerUnavailable)
            is ListTransferState.Effect.OpenExportFileSaver ->
                onEvent(ListTransferState.Event.ExportSaverUnavailable)
            is ListTransferState.Effect.ShareExportFile -> Unit
            is ListTransferState.Effect.ShowExportSavedToast -> {
                val savedPath = item.savedPath
                val text = if (savedPath != null) {
                    getString(Res.string.library_transfer_export_saved_path, savedPath)
                } else {
                    getString(Res.string.library_transfer_file_saved_toast)
                }
                showToast(text)
            }
        }
    }
}
