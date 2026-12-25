package su.afk.yummy.tv.feature.library.ui.mobile.transfer.view

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.feature.library.transfer.ListTransferState

@Composable
internal actual fun ListTransferMobileEffects(
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    effect.collectAsEffect { item ->
        when (item) {
            ListTransferState.Effect.OpenImportFilePicker ->
                onEvent(ListTransferState.Event.ImportPickerUnavailable)
            is ListTransferState.Effect.OpenExportFileSaver ->
                onEvent(ListTransferState.Event.ExportSaverUnavailable)
            else -> Unit
        }
    }
}
