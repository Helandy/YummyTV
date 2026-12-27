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
                val viewModel = appViewModel<CollectionsCatalogViewModel>()
                val state by viewModel.state.collectAsState()
                CollectionsCatalogDesktopScreen(
                    state = state,
                    effect = viewModel.effect,
                    onEvent = viewModel::setEvent,
                    canGoBack = nav.backStack.size > 1 || nav.appBackStack.isNotEmpty(),
                )
            }
            entry<CollectionDestination> { dest ->
                val viewModel = appViewModel<CollectionViewModel, CollectionViewModel.Factory>(
                    key = "collection-${dest.collectionId}",
                    creationCallback = { it.create(dest.collectionId) },
                )
                val state by viewModel.state.collectAsState()
                CollectionDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
        }
}
