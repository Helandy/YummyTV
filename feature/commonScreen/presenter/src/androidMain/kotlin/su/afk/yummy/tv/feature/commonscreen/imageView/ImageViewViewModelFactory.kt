package su.afk.yummy.tv.feature.commonscreen.imageView

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics
import su.afk.yummy.tv.feature.commonscreen.resources.Res
import su.afk.yummy.tv.feature.commonscreen.resources.image_save_failed
import su.afk.yummy.tv.feature.commonscreen.resources.image_saved
import su.afk.yummy.tv.feature.commonscreen.handler.ImageSaver
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination

internal fun createAndroidImageViewViewModel(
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
    navigateBack = { navManager.back() },
    analytics = analytics,
    saveImage = imageSaver::save,
    saveMessage = { UiText.ComposeRes(if (it) Res.string.image_saved else Res.string.image_save_failed) },
)

internal fun interface ImageViewViewModelFactory {
    fun create(
        dest: CommonScreenDestination.ImageViewDest,
    ): ImageViewViewModel
}
