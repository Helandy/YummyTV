package su.afk.yummy.tv.di.feature.watching.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.watching.usecase.LoadContinueWatchingVideosUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveNextEpisodeLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveRequestedPlaybackUseCase

val featureWatchingDomainModule = module {
    factory { LoadContinueWatchingVideosUseCase(getAnimeVideos = get(), refreshAnimeVideos = get()) }
    factory {
        ResolveContinueWatchingLaunchUseCase(
            loadContinueWatchingVideos = get(),
            migrateContinueWatchingProgress = get(),
            resolveNextEpisodeLaunch = get(),
            findDownloadedEpisode = get(),
        )
    }
    factory {
        ResolveNextEpisodeLaunchUseCase(
            fetchAnimeVideos = get(),
            getCachedAnimeVideos = get(),
            removeCachedContinueWatching = get(),
        )
    }
    factory { ResolveRequestedPlaybackUseCase(loadContinueWatchingVideos = get(), getAnimeDetails = get()) }
}
