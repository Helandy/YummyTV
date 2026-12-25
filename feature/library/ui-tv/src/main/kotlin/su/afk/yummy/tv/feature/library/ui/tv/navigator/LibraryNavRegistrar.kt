package su.afk.yummy.tv.feature.library.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.library.ITvLibraryEntry
import su.afk.yummy.tv.feature.library.ui.tv.LibraryHistoryTvScreen
import su.afk.yummy.tv.feature.library.ui.tv.LibraryTvScreen
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.history.LibraryHistoryViewModel
import su.afk.yummy.tv.feature.library.navigator.LibraryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryHistoryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.ui.tv.transfer.ListTransferTvScreen
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

class LibraryNavRegistrar() : ITvLibraryEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<LibraryDestination> { _ ->
                val viewModel = appViewModel<LibraryViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    LibraryTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<LibraryHistoryDestination> { _ ->
                val viewModel = appViewModel<LibraryHistoryViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    LibraryHistoryTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<LibraryListTransferDestination> { _ ->
                val viewModel = appViewModel<ListTransferViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ListTransferTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
