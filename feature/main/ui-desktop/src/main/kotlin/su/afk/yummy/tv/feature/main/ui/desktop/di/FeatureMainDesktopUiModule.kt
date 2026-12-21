package su.afk.yummy.tv.feature.main.ui.desktop.di

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.withContext
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.currentAccountDataOwner
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.feature.player.handler.DesktopProgressHandler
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
import su.afk.yummy.tv.feature.main.ui.desktop.progress.DesktopProgressTracker
import su.afk.yummy.tv.feature.player.desktop.engine.DesktopPlaybackBridge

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
    single {
        val account = get<YaniAccountSettingsStore>()
        val progress = get<DesktopProgressHandler>()
        DesktopProgressTracker(
            engine = get(),
            currentOwner = { account.yaniUserId.currentAccountDataOwner().takeIf { it > 0 } },
            save = { owner, player, position, duration ->
                withContext(AccountDataOwner(owner)) {
                    progress.save(player, position, duration)
                }
            },
        )
    } onClose { it?.close() }
    single<DesktopPlaybackBridge> { get<DesktopProgressTracker>() }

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
