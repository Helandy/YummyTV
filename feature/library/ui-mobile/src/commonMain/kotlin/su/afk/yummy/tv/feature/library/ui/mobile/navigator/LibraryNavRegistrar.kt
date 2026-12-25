package su.afk.yummy.tv.feature.library.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.library.IMobileLibraryEntry
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.ui.mobile.LibraryMobileScreen
import su.afk.yummy.tv.feature.library.ui.mobile.transfer.ListTransferMobileScreen
import su.afk.yummy.tv.feature.library.navigator.LibraryDestination
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

class LibraryNavRegistrar() : IMobileLibraryEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<LibraryDestination> {
                val viewModel = appViewModel<LibraryViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    LibraryMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<LibraryListTransferDestination> {
                val viewModel = appViewModel<ListTransferViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ListTransferMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
