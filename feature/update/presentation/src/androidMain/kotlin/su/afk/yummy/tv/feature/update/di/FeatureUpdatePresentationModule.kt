package su.afk.yummy.tv.feature.update.di

import java.io.File
import org.koin.dsl.module
import su.afk.yummy.tv.feature.update.UpdateAnalytics
import su.afk.yummy.tv.feature.update.UpdateViewModel
import su.afk.yummy.tv.feature.update.handler.UpdateInstallHandler

val featureUpdatePresentationModule = module {
    factory { UpdateAnalytics(tracker = get(), sdkInt = su.afk.yummy.tv.core.utils.system.PlatformInfo.sdkInt) }
    factory {
        UpdateViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            updateInstallHandler = get(),
            stringProvider = get(),
            fileExists = { File(it).exists() },
            analytics = get(),
        )
    }
    factory {
        UpdateInstallHandler(
            startUpdateDownload = get(),
            observeUpdateDownload = get(),
            apkInstallRepository = get(),
            analytics = get(),
        )
    }
}
