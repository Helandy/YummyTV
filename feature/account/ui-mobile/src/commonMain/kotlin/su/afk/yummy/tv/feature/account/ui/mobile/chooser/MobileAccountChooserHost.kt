package su.afk.yummy.tv.feature.account.ui.mobile.chooser

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountSessionHost
import su.afk.yummy.tv.feature.account.ui.mobile.chooser.view.MobileAccountChooserSheet

/** Сохраняет текущую навигацию при отмене и пересоздаёт граф после смены владельца. */
@Composable
fun MobileAccountChooserHost(
    onPrepareGraph: (Boolean) -> Unit,
    onGraphReady: () -> Unit,
    content: @Composable (overlay: @Composable () -> Unit) -> Unit,
) {
    AccountSessionHost(
        isTelevision = false,
        deferGraphUntilOpen = false,
        onPrepareGraph = onPrepareGraph,
        onGraphReady = { onGraphReady() },
        chooserOverlay = { state, _, onEvent, parent ->
            MobileAccountChooserSheet(state, onEvent, parent)
        },
    ) { overlay, _ ->
        content(overlay)
    }
}
