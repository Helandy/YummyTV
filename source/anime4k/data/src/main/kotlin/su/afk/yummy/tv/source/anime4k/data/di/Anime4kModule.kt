package su.afk.yummy.tv.source.anime4k.data.di

import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.BuildConfig
import su.afk.yummy.tv.source.anime4k.data.flag.Anime4kFeatureGate
import su.afk.yummy.tv.source.anime4k.data.repository.AvailabilityAnime4kRepository
import su.afk.yummy.tv.source.anime4k.data.source.AndroidAnime4kMessages
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraVideoRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kMessages
import su.afk.yummy.tv.source.anime4k.domain.repository.Anime4kRepository

internal interface Anime4kModule {

    companion object {

        fun provideFeatureGate(featureToggleProvider: FeatureToggleProvider): Anime4kFeatureGate =
            Anime4kFeatureGate(featureToggleProvider, forceEnabled = BuildConfig.DEBUG)
    }
}
