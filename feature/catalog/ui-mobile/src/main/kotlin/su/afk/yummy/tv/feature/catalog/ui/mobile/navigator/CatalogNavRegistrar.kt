package su.afk.yummy.tv.feature.catalog.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.catalog.IMobileCatalogEntry
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.ui.mobile.CatalogMobileScreen
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination

class CatalogNavRegistrar() : IMobileCatalogEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CatalogDestination> { destination ->
                val viewModel = appViewModel<CatalogViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    CatalogMobileScreen(
                        dest = destination,
                        state = state,
                        effect = effect,
                        onEvent = onEvent
                    )
                }
            }
        }
}
