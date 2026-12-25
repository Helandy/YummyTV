package su.afk.yummy.tv.feature.library.ui.mobile.transfer.view

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.feature.library.transfer.ListTransferState

@Composable
internal expect fun ListTransferMobileEffects(
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
)
