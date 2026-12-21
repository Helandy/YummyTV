package su.afk.yummy.tv.feature.library.ui.desktop.navigator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.di.appViewModelWithParams
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.library.IDesktopLibraryEntry
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.ui.desktop.LibraryDesktopScreen
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.ListTransferDesktopScreen
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.navigator.LibraryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryHistoryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

class LibraryDesktopNavRegistrar : IDesktopLibraryEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<LibraryDestination> {
                LibraryEntry(nav, history = false)
            }
            entry<LibraryHistoryDestination> {
                LibraryEntry(nav, history = true)
            }
            entry<LibraryListTransferDestination> {
                val presenter = appViewModelWithParams<ListTransferViewModel> {
                    parametersOf({ nav.back() })
                }
                val state by presenter.state.collectAsState()
                ListTransferDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
        }
}

@Composable
private fun LibraryEntry(nav: INavigationManager, history: Boolean) {
    val presenter = appViewModel<LibraryViewModel>(key = if (history) "library-history" else "library")
    LaunchedEffect(presenter) {
        if (history) presenter.setEvent(LibraryState.Event.TabSelected(LibraryTab.HISTORY))
        presenter.setEvent(LibraryState.Event.ScreenResumed)
    }
    val state by presenter.state.collectAsState()
    LibraryDesktopScreen(
        state = state,
        effect = presenter.effect,
        onEvent = presenter::setEvent,
    )
}
