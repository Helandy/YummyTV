package su.afk.yummy.tv.feature.main.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileKeyboardShortcuts
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileNavigationHolder

val featureMainUiMobileModule = module {
    single { MobileMainGraph(appClock = get(), navManager = get(), backStackHost = get(), navigationHolder = get()) }
    single { MobileKeyboardShortcuts(navManager = get()) }
    single { MobileNavigationHolder(
            account = get(),
            bloggerVideos = get(),
            collection = get(),
            community = get(),
            comments = get(),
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
            catalog = get(),
            settings = get(),
            videoDownload = get(),
            watchLater = get(),
            playerSetup = get(),
            update = get(),
            errorScreen = get(),
            imageView = get(),
        ) }
}
