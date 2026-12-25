package su.afk.yummy.tv.feature.collection.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.IMobileCollectionEntry
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.ui.mobile.CollectionMobileScreen
import su.afk.yummy.tv.feature.collection.ui.mobile.catalog.CollectionsCatalogMobileScreen
import su.afk.yummy.tv.feature.collection.navigator.CollectionDestination
import su.afk.yummy.tv.feature.collection.navigator.CollectionsCatalogDestination

class CollectionNavRegistrar() : IMobileCollectionEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CollectionDestination> { dest ->
                val viewModel = appViewModel<CollectionViewModel, CollectionViewModel.Factory>(
                    key = "mobile-collection-${dest.collectionId}",
                    creationCallback = { factory -> factory.create(dest.collectionId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    CollectionMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<CollectionsCatalogDestination> {
                val viewModel = appViewModel<CollectionsCatalogViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    CollectionsCatalogMobileScreen(
                        state = state,
                        effect = effect,
                        onEvent = onEvent
                    )
                }
            }
        }
}
