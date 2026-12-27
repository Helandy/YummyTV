package su.afk.yummy.tv.feature.main.ui.desktop.di

import androidx.navigation3.runtime.NavKey
import org.koin.dsl.module
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.di.core.navigation.coreNavigationModule
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigator
import su.afk.yummy.tv.feature.main.ui.desktop.DesktopSectionLog
import su.afk.yummy.tv.feature.main.ui.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.DesktopNavigationHolder
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.DesktopRootTabs
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.ErrorDesktopNavRegistrar
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.ImageViewDesktopNavRegistrar

val featureMainDesktopUiModule = module {
    includes(coreNavigationModule)

    factory<Map<RootTab, NavKey>> { DesktopRootTabs.provideRootTabs() }
    single { DesktopSectionLog() }
    single<DesktopSettingsDiagnostics> {
        val log = get<DesktopSectionLog>()
        val cleanup = get<StorageCleanup>()
        object : DesktopSettingsDiagnostics {
            override suspend fun saveLog(path: String) = log.save(path)
            override suspend fun shareDiagnostics() = DesktopFileDialog.shareFile(log.shareUri())
            override suspend fun purgeStorageCaches() = cleanup.purgeAllCaches()
        }
    }

    single { DesktopImageSaver(get()) }
    factory { ImageViewNavigator() }
    single<IImageViewNavigator> { get<ImageViewNavigator>() }
    factory { ErrorDesktopNavRegistrar() }
    factory<IErrorScreenEntry> { get<ErrorDesktopNavRegistrar>() }
    factory { ImageViewDesktopNavRegistrar() }
    factory<IImageViewEntry> { get<ImageViewDesktopNavRegistrar>() }

    single {
        DesktopNavigationHolder(
            account = get(),
            bloggerVideos = get(),
            catalog = get(),
            collection = get(),
            comments = get(),
            community = get(),
            details = get(),
            faq = get(),
            glossary = get(),
            home = get(),
            library = get(),
            messages = get(),
            sitePages = get(),
            player = get(),
            posts = get(),
            reviews = get(),
            schedule = get(),
            settings = get(),
            update = get(),
            videoDownload = get(),
            watchLater = get(),
            errorScreen = get(),
            imageView = get(),
        )
    }
}
