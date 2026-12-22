package su.afk.yummy.tv.feature.update.di

import java.io.File
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.update.UpdateAnalytics
import su.afk.yummy.tv.feature.update.UpdateViewModel
import su.afk.yummy.tv.feature.update.handler.UpdateInstallHandler
import su.afk.yummy.tv.feature.update.resources.Res
import su.afk.yummy.tv.feature.update.resources.update_error_fallback_message

val featureUpdatePresentationModule = module {
    factory { UpdateAnalytics(tracker = get(), sdkInt = su.afk.yummy.tv.core.utils.system.PlatformInfo.sdkInt) }
    factory {
        val nav = get<INavigationManager>()
        UpdateViewModel(
            errorHandler = get(),
            retryStorage = get(),
            navigateBack = { nav.back() },
            updateInstallHandler = get(),
            fallbackMessage = { getString(Res.string.update_error_fallback_message) },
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
