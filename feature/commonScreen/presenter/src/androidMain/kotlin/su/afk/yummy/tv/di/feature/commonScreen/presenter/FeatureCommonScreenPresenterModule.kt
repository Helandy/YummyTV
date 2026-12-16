package su.afk.yummy.tv.di.feature.commonScreen.presenter

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.error.api.ErrorDestinationFactory
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics
import su.afk.yummy.tv.feature.commonscreen.errorScreen.ErrorNavigator
import su.afk.yummy.tv.feature.commonscreen.errorScreen.ErrorNavigatorRegister
import su.afk.yummy.tv.feature.commonscreen.errorScreen.ErrorViewModel
import su.afk.yummy.tv.feature.commonscreen.errorScreen.ErrorViewModelFactory
import su.afk.yummy.tv.feature.commonscreen.errorScreen.createAndroidErrorViewModel
import su.afk.yummy.tv.feature.commonscreen.handler.ImageSaver
import su.afk.yummy.tv.feature.commonscreen.handler.MediaStoreImageSaver
import su.afk.yummy.tv.feature.commonscreen.imageView.ImageViewViewModel
import su.afk.yummy.tv.feature.commonscreen.imageView.ImageViewViewModelFactory
import su.afk.yummy.tv.feature.commonscreen.imageView.createAndroidImageViewViewModel
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigatorRegister

val featureCommonScreenPresenterModule = module {
    factory { CommonScreenAnalytics(tracker = get()) }
    factory { ErrorNavigator() }
    factory { ErrorNavigatorRegister() }
    factory { ErrorViewModelFactory { dest -> createAndroidErrorViewModel(
            dest = dest,
            errorHandler = get(),
            retryStorage = get(),
            navManager = get(),
            analytics = get(),
        ) } }
    factory { MediaStoreImageSaver(context = get(), okHttpClient = get(named("DownloadOkHttp"))) }
    factory { ImageViewViewModelFactory { dest -> createAndroidImageViewViewModel(
            dest = dest,
            errorHandler = get(),
            retryStorage = get(),
            navManager = get(),
            analytics = get(),
            imageSaver = get(),
        ) } }
    factory { ImageViewNavigator() }
    factory { ImageViewNavigatorRegister() }
    factory<ImageSaver> { get<MediaStoreImageSaver>() }
    factory<IErrorScreenEntry> { get<ErrorNavigatorRegister>() }
    single<ErrorDestinationFactory> { get<ErrorNavigator>() }
    factory<IImageViewEntry> { get<ImageViewNavigatorRegister>() }
    single<IImageViewNavigator> { get<ImageViewNavigator>() }
}
