package su.afk.yummy.tv.di.feature.player.uiandroid

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.feature.player.ui.android.PlayerBrightnessController
import su.afk.yummy.tv.feature.player.ui.android.PlayerDataSourceFactory
import su.afk.yummy.tv.feature.player.ui.android.PlayerQualitySignals
import su.afk.yummy.tv.feature.player.ui.android.PlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.android.deeplink.LocalVideoDeepLinkResolver
import su.afk.yummy.tv.feature.player.ui.android.service.DefaultPlayerPlaybackCacheRepository
import su.afk.yummy.tv.feature.player.ui.android.service.DefaultPlayerPlaybackConfig
import su.afk.yummy.tv.feature.player.ui.android.service.PlayerCastPlayerFactory
import su.afk.yummy.tv.feature.player.ui.android.service.PlayerExoPlayerFactory
import su.afk.yummy.tv.feature.player.ui.android.service.PlayerPlaybackConfig
import su.afk.yummy.tv.feature.player.ui.android.service.PlayerStreamingCacheProvider

val featurePlayerUiAndroidModule = module {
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
    factory<DeepLinkResolver>(named("FeaturePlayerUiAndroid.bindLocalVideoDeepLinkResolver")) { get<LocalVideoDeepLinkResolver>() }
    single<PlayerPlaybackConfig> { get<DefaultPlayerPlaybackConfig>() }
    single<PlayerPlaybackCacheRepository> { get<DefaultPlayerPlaybackCacheRepository>() }
}
