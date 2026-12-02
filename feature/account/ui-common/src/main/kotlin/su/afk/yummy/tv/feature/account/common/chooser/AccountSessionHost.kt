package su.afk.yummy.tv.feature.account.common.chooser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.chooser.AccountChooserViewModel

/**
 * Общий хост жизненного цикла сессии для ТВ и Mobile:
 * пересоздаёт дочерний [ViewModelStore] и сбрасывает навигацию только при реальной смене
 * [AccountChooserState.State.activeUserId], сохраняя текущую навигацию при отмене выбора.
 */
@Composable
fun AccountSessionHost(
    isTelevision: Boolean,
    deferGraphUntilOpen: Boolean,
    onPrepareGraph: (accountChanged: Boolean) -> Unit,
    onGraphReady: (Int) -> Unit,
    loadingContent: @Composable () -> Unit = {},
    chooserOverlay: @Composable (
        state: AccountChooserState.State,
        effect: Flow<AccountChooserState.Effect>,
        onEvent: (Event) -> Unit,
        parentOwner: ViewModelStoreOwner,
    ) -> Unit,
    content: @Composable (overlay: @Composable () -> Unit, isOverlayVisible: Boolean) -> Unit,
) {
    val chooser: AccountChooserViewModel = hiltViewModel()
    val parent = checkNotNull(LocalViewModelStoreOwner.current)
    LaunchedEffect(chooser, isTelevision) { chooser.setEvent(Event.Start(isTelevision = isTelevision)) }
    var graphOwnerId by remember { mutableStateOf<Int?>(null) }

    ScreenNavigator(chooser) { state, effect, onEvent ->
        val showOverlay = state.phase == Phase.CHOOSE || state.phase == Phase.SIGN_IN
        val canMountGraph = state.phase != Phase.LOADING &&
            (!deferGraphUntilOpen || graphOwnerId != null || state.phase == Phase.OPEN)

        if (canMountGraph) {
            LaunchedEffect(state.activeUserId) {
                val previous = graphOwnerId
                onPrepareGraph(previous != null && previous != state.activeUserId)
                graphOwnerId = state.activeUserId
            }
        }

        when {
            state.phase == Phase.LOADING -> loadingContent()
            canMountGraph && graphOwnerId == state.activeUserId -> {
                key(state.activeUserId) {
                    val owner = remember { AccountScopedViewModelStore(parent) }
                    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
                    CompositionLocalProvider(
                        LocalViewModelStoreOwner provides owner,
                        LocalOpenAccountChooser provides { onEvent(Event.OpenChooser) },
                    ) {
                        content(
                            {
                                if (showOverlay) {
                                    chooserOverlay(state, effect, onEvent, parent)
                                }
                            },
                            showOverlay,
                        )
                    }
                    LaunchedEffect(owner, state.phase) {
                        if (state.phase == Phase.OPEN) onGraphReady(state.activeUserId)
                    }
                }
            }

            showOverlay -> chooserOverlay(state, effect, onEvent, parent)
            else -> loadingContent()
        }
    }
}
