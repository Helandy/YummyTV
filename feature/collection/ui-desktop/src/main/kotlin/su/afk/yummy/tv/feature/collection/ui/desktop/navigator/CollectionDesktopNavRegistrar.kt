package su.afk.yummy.tv.feature.collection.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.IDesktopCollectionEntry
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.ui.desktop.CollectionDesktopScreen
import su.afk.yummy.tv.feature.collection.ui.desktop.catalog.CollectionsCatalogDesktopScreen
import su.afk.yummy.tv.feature.collection.navigator.CollectionDestination
import su.afk.yummy.tv.feature.collection.navigator.CollectionsCatalogDestination

class CollectionDesktopNavRegistrar : IDesktopCollectionEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CollectionsCatalogDestination> {
                val presenter = appViewModel<CollectionsCatalogViewModel>()
                val state by presenter.state.collectAsState()
                CollectionsCatalogDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
            entry<CollectionDestination> { dest ->
                val presenter = appViewModel<CollectionViewModel, CollectionViewModel.Factory>(
                    key = "collection-${dest.collectionId}",
                    creationCallback = { it.create(dest.collectionId) },
                )
                val state by presenter.state.collectAsState()
                CollectionDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
