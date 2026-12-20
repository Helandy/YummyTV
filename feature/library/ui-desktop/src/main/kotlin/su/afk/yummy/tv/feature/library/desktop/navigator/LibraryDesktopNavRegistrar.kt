package su.afk.yummy.tv.feature.library.desktop.navigator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.di.appViewModelWithParams
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.library.IDesktopLibraryEntry
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.desktop.LibraryDesktopScreen
import su.afk.yummy.tv.feature.library.desktop.ListTransferDesktopScreen
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.navigator.LibraryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryHistoryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

class LibraryDesktopNavRegistrar : IDesktopLibraryEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<LibraryDestination> {
                val presenter = appViewModel<LibraryViewModel>()
                val cardSize = LocalDesktopCardSize.current
                LaunchedEffect(presenter) {
                    presenter.setEvent(LibraryState.Event.ScreenResumed)
                }
                val state by presenter.state.collectAsState()
                LibraryDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                    cardSize = cardSize,
                    onOpenAnime = { animeId, _, _, _ -> nav.navigate(DetailsDestination(animeId)) },
                    onOpenListTransfer = { nav.navigate(LibraryListTransferDestination) },
                )
            }
            entry<LibraryHistoryDestination> {
                val presenter = appViewModel<LibraryViewModel>(key = "library-history")
                val cardSize = LocalDesktopCardSize.current
                LaunchedEffect(presenter) {
                    presenter.setEvent(LibraryState.Event.TabSelected(LibraryTab.HISTORY))
                    presenter.setEvent(LibraryState.Event.ScreenResumed)
                }
                val state by presenter.state.collectAsState()
                LibraryDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                    cardSize = cardSize,
                    onOpenAnime = { animeId, _, _, _ -> nav.navigate(DetailsDestination(animeId)) },
                    onOpenListTransfer = { nav.navigate(LibraryListTransferDestination) },
                )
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
