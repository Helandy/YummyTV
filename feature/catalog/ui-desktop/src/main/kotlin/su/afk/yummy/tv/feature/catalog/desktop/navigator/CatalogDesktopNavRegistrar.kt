package su.afk.yummy.tv.feature.catalog.desktop.navigator

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.IDesktopCatalogEntry
import su.afk.yummy.tv.feature.catalog.desktop.CatalogSearchDesktopScreen
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination

class CatalogDesktopNavRegistrar : IDesktopCatalogEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CatalogDestination> { dest ->
                val presenter = appViewModel<CatalogViewModel>()
                val grid = rememberLazyGridState()
                val cardSize = LocalDesktopCardSize.current
                LaunchedEffect(dest.initialQuery) {
                    if (dest.initialQuery.isNotBlank()) {
                        presenter.setEvent(CatalogState.Event.ExternalSearchSubmitted(dest.initialQuery))
                    }
                }
                val state by presenter.state.collectAsState()
                CatalogSearchDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                    cardSize = cardSize,
                    grid = grid,
                    onOpenItem = { item -> nav.navigate(DetailsDestination(item.id)) },
                )
            }
        }
}
