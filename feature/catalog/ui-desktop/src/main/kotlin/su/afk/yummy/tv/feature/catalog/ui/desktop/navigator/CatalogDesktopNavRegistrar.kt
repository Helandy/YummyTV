package su.afk.yummy.tv.feature.catalog.ui.desktop.navigator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.IDesktopCatalogEntry
import su.afk.yummy.tv.feature.catalog.ui.desktop.CatalogDesktopScreen
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination

class CatalogDesktopNavRegistrar : IDesktopCatalogEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CatalogDestination> { dest ->
                val presenter = appViewModel<CatalogViewModel>()
                LaunchedEffect(dest.initialQuery) {
                    if (dest.initialQuery.isNotBlank()) {
                        presenter.setEvent(CatalogState.Event.ExternalSearchSubmitted(dest.initialQuery))
                    }
                }
                val state by presenter.state.collectAsState()
                CatalogDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
        }
}
