package su.afk.yummy.tv.feature.watchlater.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterNavigator

val featureWatchLaterPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val details = get<IDetailsNavigator>()
        WatchLaterViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            observeWatchLater = get(),
            removeWatchLaterEpisode = get(),
            openEpisode = { id, episode ->
                nav.navigate(details.getEpisodesDest(animeId = id, pendingEpisode = episode))
            },
        )
    }
    factory { WatchLaterNavigator() }
    single<IWatchLaterNavigator> { get<WatchLaterNavigator>() }
}
