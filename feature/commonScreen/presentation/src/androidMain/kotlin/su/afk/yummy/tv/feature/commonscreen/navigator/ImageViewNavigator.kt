package su.afk.yummy.tv.feature.commonscreen.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.imageView.ImageViewScreen
import su.afk.yummy.tv.feature.commonscreen.imageView.ImageViewViewModel
import su.afk.yummy.tv.feature.commonscreen.imageView.ImageViewViewModelFactory

class ImageViewNavigatorRegister() : IImageViewEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ImageViewDest> { dest ->
                val vm = appViewModel<ImageViewViewModel, ImageViewViewModelFactory>(
                    key = "ImageViewDest:${dest.selectedIndex}:${dest.imageUrls.firstOrNull()}",
                ) { it.create(dest) }
                ScreenNavigator(vm) { state, effect, onEvent ->
                    ImageViewScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
