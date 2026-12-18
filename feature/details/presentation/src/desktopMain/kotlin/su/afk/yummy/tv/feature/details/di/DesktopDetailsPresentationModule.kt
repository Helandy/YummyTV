package su.afk.yummy.tv.feature.details.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.viewingorder.createAndroidViewingOrderViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.subscriptions.createAndroidSubscriptionsViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.screenshots.createAndroidScreenshotsViewModel
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

val desktopDetailsPresentationModule = module {
    factory {
        ViewingOrderViewModel.Factory { animeId ->
            createAndroidViewingOrderViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeDetails = get(),
                analytics = get(),
            )
        }
    }
    factory {
        SubscriptionsViewModel.Factory { animeId ->
            createAndroidSubscriptionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                subscriptionHandler = get(),
                analytics = get(),
                appLifecycleSettingsStore = get(),
            )
        }
    }
    factory {
        ScreenshotsViewModel.Factory { animeId ->
            createAndroidScreenshotsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeDetails = get(),
                getAnimeEpisodeFrames = get(),
                analytics = get(),
                imageViewNavigator = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val downloads = get<IVideoDownloadNavigator>()
        val playerNavigator = get<IPlayerNavigator>()
        DetailsPlayback(
            confirmOpen = { true },
            select = { video, _, _ -> DetailsPlayerSelection.Navigate(video) },
            prepare = { video, title, id, poster, resumeMs ->
                {
                    nav.navigate(
                        playerNavigator.getPlayerDest(
                            iframeUrl = video.iframeUrl,
                            animeTitle = title,
                            episode = video.episode,
                            playerName = video.player,
                            dubbing = video.dubbing,
                            selectedVideoId = video.id,
                            selectedPlayerId = video.playerId,
                            animeId = id,
                            posterUrl = poster,
                            resumeFromMs = resumeMs,
                        ),
                    )
                }
            },
            openDownload = { nav.navigate(downloads.getVideoDownloadDest()) },
        )
    }
}
