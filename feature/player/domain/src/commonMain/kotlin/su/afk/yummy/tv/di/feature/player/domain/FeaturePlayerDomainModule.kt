package su.afk.yummy.tv.di.feature.player.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.domain.player.usecase.ClearEpisodeWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.DownloadOpenSubtitlesTrackUseCase
import su.afk.yummy.tv.domain.player.usecase.ForgetExtraSourceSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.GetAllohaTrackPreferenceUseCase
import su.afk.yummy.tv.domain.player.usecase.GetAnimeWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.GetMeaningfulVideoProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.GetPlayerSourceGraphUseCase
import su.afk.yummy.tv.domain.player.usecase.GetWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.InvalidatePlayerStreamCacheUseCase
import su.afk.yummy.tv.domain.player.usecase.MarkEpisodeWatchedLocallyUseCase
import su.afk.yummy.tv.domain.player.usecase.ObserveWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.PurgePlayerPlaybackCacheUseCase
import su.afk.yummy.tv.domain.player.usecase.ReleasePlayerStreamSessionsUseCase
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveAllohaAudioSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveAllohaSubtitleSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveContinueTargetUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.SearchOpenSubtitlesUseCase
import su.afk.yummy.tv.domain.player.usecase.SuppressContinueWatchingDisplayUseCase

val featurePlayerDomainModule = module {
    factory { ClearEpisodeWatchProgressUseCase(repository = get()) }
    factory { DownloadOpenSubtitlesTrackUseCase(repositories = getAll<OpenSubtitlesRepository>().toSet()) }
    factory { ForgetExtraSourceSelectionUseCase(repositories = getAll<ExtraStreamRepository>().toSet()) }
    factory { GetAllohaTrackPreferenceUseCase(repository = get()) }
    factory { GetAnimeWatchProgressUseCase(repository = get()) }
    factory { GetMeaningfulVideoProgressUseCase(repository = get()) }
    factory { GetPlayerSourceGraphUseCase(repository = get()) }
    factory { GetWatchProgressUseCase(repository = get()) }
    factory { InvalidatePlayerStreamCacheUseCase(repository = get()) }
    factory { MarkEpisodeWatchedLocallyUseCase(repository = get(), clock = get()) }
    factory { ObserveWatchProgressUseCase(repository = get()) }
    factory { PurgePlayerPlaybackCacheUseCase(repository = get()) }
    factory { ReleasePlayerStreamSessionsUseCase(repository = get()) }
    factory { ResolvePlayerStreamUseCase(repository = get()) }
    factory { SaveAllohaAudioSelectionUseCase(repository = get()) }
    factory { SaveAllohaSubtitleSelectionUseCase(repository = get()) }
    factory { SaveContinueTargetUseCase(repository = get(), clock = get()) }
    factory { SaveWatchProgressUseCase(repository = get(), clock = get()) }
    factory { SearchOpenSubtitlesUseCase(repositories = getAll<OpenSubtitlesRepository>().toSet()) }
    factory { SuppressContinueWatchingDisplayUseCase(repository = get(), clock = get()) }
}
