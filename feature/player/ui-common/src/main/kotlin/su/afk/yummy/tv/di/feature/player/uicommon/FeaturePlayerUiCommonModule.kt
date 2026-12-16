package su.afk.yummy.tv.di.feature.player.uicommon

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.feature.player.common.PlayerBrightnessController
import su.afk.yummy.tv.feature.player.common.PlayerDataSourceFactory
import su.afk.yummy.tv.feature.player.common.PlayerQualitySignals
import su.afk.yummy.tv.feature.player.common.PlayerVolumeController
import su.afk.yummy.tv.feature.player.common.deeplink.LocalVideoDeepLinkResolver
import su.afk.yummy.tv.feature.player.common.service.DefaultPlayerPlaybackCacheRepository
import su.afk.yummy.tv.feature.player.common.service.DefaultPlayerPlaybackConfig
import su.afk.yummy.tv.feature.player.common.service.PlayerCastPlayerFactory
import su.afk.yummy.tv.feature.player.common.service.PlayerExoPlayerFactory
import su.afk.yummy.tv.feature.player.common.service.PlayerPlaybackConfig
import su.afk.yummy.tv.feature.player.common.service.PlayerStreamingCacheProvider

val featurePlayerUiCommonModule = module {
    single { PlayerBrightnessController(settingsStore = get(), scope = get(named("DefaultApplicationScope"))) }
    single { PlayerDataSourceFactory(okHttpClient = get(named("StreamingOkHttp"))) }
    single { PlayerQualitySignals() }
    single { PlayerVolumeController(settingsStore = get(), scope = get(named("DefaultApplicationScope"))) }
    factory { LocalVideoDeepLinkResolver(context = get(), playerNavigator = get()) }
    factory { DefaultPlayerPlaybackCacheRepository(cacheProvider = get()) }
    factory { PlayerCastPlayerFactory(analyticsTracker = get()) }
    factory { PlayerExoPlayerFactory(
            playbackConfig = get(),
            settingsStore = get(),
            analyticsTracker = get(),
            qualitySignals = get(),
        ) }
    single { DefaultPlayerPlaybackConfig(
            context = get(),
            downloadPlaybackCache = get(),
            streamingCacheProvider = get(),
            httpDataSourceFactory = get(),
        ) }
    single { PlayerStreamingCacheProvider(context = get()) }
    factory<DeepLinkResolver>(named("FeaturePlayerUiCommon.bindLocalVideoDeepLinkResolver")) { get<LocalVideoDeepLinkResolver>() }
    single<PlayerPlaybackConfig> { get<DefaultPlayerPlaybackConfig>() }
    single<PlayerPlaybackCacheRepository> { get<DefaultPlayerPlaybackCacheRepository>() }
}
