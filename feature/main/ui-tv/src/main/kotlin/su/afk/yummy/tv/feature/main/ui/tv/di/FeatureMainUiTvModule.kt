package su.afk.yummy.tv.feature.main.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.main.ui.tv.TvMainGraph
import su.afk.yummy.tv.feature.main.ui.tv.navigation.TvNavigationHolder

val featureMainUiTvModule = module {
    single { TvMainGraph(appClock = get(), navManager = get(), backStackHost = get(), navigationHolder = get()) }
    single {
        TvNavigationHolder(
            account = get(),
            bloggerVideos = get(),
            collection = get(),
            comments = get(),
            details = get(),
            home = get(),
            library = get(),
            player = get(),
            posts = get(),
            reviews = get(),
            schedule = get(),
            catalog = get(),
            settings = get(),
            playerSetup = get(),
            update = get(),
            errorScreen = get(),
            imageView = get(),
        )
    }
}
