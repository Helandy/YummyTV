package su.afk.yummy.tv.feature.watchlater.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterNavigator

val featureWatchLaterPresentationModule = module {
    factory {
        WatchLaterViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            observeWatchLater = get(),
            removeWatchLaterEpisode = get(),
        )
    }
    factory { WatchLaterNavigator() }
    single<IWatchLaterNavigator> { get<WatchLaterNavigator>() }
}
