package su.afk.yummy.tv.feature.commonscreen.imageView

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics
import su.afk.yummy.tv.feature.commonscreen.handler.ImageSaver
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination

internal fun createImageViewViewModel(
    dest: CommonScreenDestination.ImageViewDest,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    navManager: INavigationManager,
    analytics: CommonScreenAnalytics,
    imageSaver: ImageSaver,
): ImageViewViewModel = ImageViewViewModel(
    imageUrls = dest.imageUrls,
    initialIndex = dest.selectedIndex,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    nav = navManager,
    analytics = analytics,
    saveImage = imageSaver::save,
)

internal fun interface ImageViewViewModelFactory {
    fun create(
        dest: CommonScreenDestination.ImageViewDest,
    ): ImageViewViewModel
}
