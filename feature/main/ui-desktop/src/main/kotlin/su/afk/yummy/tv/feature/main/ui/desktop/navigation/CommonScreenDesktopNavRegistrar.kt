package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.dialogWindow
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.main.ui.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.main.ui.desktop.view.ErrorDesktopScreen
import su.afk.yummy.tv.feature.main.ui.desktop.view.ImageViewerDesktop

class ErrorDesktopNavRegistrar : IErrorScreenEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ErrorNavigatorDest> { dest ->
                val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
                val retryStorage = remember(koin) { koin.get<RetryStorage>() }
                val retryAction: (() -> Unit)? = dest.error.retryKey?.let { retryKey ->
                    {
                        nav.back()
                        retryStorage.consume(retryKey)?.invoke()
                    }
                }
                ErrorDesktopScreen(
                    error = dest.error,
                    onBack = nav::back,
                    onRetry = retryAction,
                )
            }
        }
}

class ImageViewDesktopNavRegistrar : IImageViewEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ImageViewDest>(metadata = dialogWindow()) { dest ->
                val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
                val saver = remember(koin) { koin.get<DesktopImageSaver>() }
                ImageViewerDesktop(
                    destination = dest,
                    saver = saver,
                    onClose = nav::back,
                )
            }
        }
}
