package su.afk.yummy.tv.data.player.di

import su.afk.yummy.tv.data.player.extractor.extra.ExtraSourceExtractor
import su.afk.yummy.tv.data.player.repository.DefaultAllohaTrackPreferenceRepository
import su.afk.yummy.tv.data.player.repository.DefaultPlayerSourceRepository
import su.afk.yummy.tv.data.player.repository.DefaultPlayerStreamRepository
import su.afk.yummy.tv.data.player.repository.DefaultWatchProgressRepository
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor

object PlayerDataModule {

    internal fun providePlayerStreamRepository(
        repository: DefaultPlayerStreamRepository,
    ): PlayerStreamRepository = repository

    internal fun providePlayerSourceRepository(
        repository: DefaultPlayerSourceRepository,
    ): PlayerSourceRepository = repository

    internal fun provideWatchProgressRepository(
        repository: DefaultWatchProgressRepository,
    ): WatchProgressRepository = repository

    internal fun provideAllohaTrackPreferenceRepository(
        repository: DefaultAllohaTrackPreferenceRepository,
    ): AllohaTrackPreferenceRepository = repository

    internal fun provideExtraSourceExtractor(extractor: ExtraSourceExtractor): PlayerStreamExtractor =
        extractor
}

internal interface PlayerOptionalSourcesModule {
    /** Позволяет отключать `:external:opensubtitles`: без модуля набор просто пуст. */

}
