package su.afk.yummy.tv.feature.home.di

import kotlinx.coroutines.flow.StateFlow
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveRequestedPlaybackUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.IHomeNavigator
import su.afk.yummy.tv.feature.home.deeplink.ContinueWatchingDeepLinkResolver
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.HomeNavigator
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

val featureHomePresentationModule = module {
    includes(featureHomeCommonPresentationModule)
    factory<HomePreviewChannelBridge> {
        val tvIntegration = get<ITvIntegration>()
        object : HomePreviewChannelBridge {
            override val isSupported: Boolean get() = tvIntegration.isSupported
            override val previewChannelBrowsable: StateFlow<Boolean> get() = tvIntegration.previewChannelBrowsable
            override fun requestPreviewChannelBrowsable() = tvIntegration.requestPreviewChannelBrowsable()
        }
    }
    factory { ContinueWatchingDeepLinkResolver() }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val playerNavigator = get<IPlayerNavigator>()
        val resolveContinueWatchingLaunch = get<ResolveContinueWatchingLaunchUseCase>()
        val resolveRequestedPlayback = get<ResolveRequestedPlaybackUseCase>()
        ContinueWatchingLaunchViewModelFactory { destination ->
            ContinueWatchingLaunchViewModel(
                animeId = destination.animeId,
                explicit = destination.isExplicit,
                errorHandler = get(),
                retryStorage = get(),
                isCurrent = { nav.backStack.lastOrNull() == destination },
                replaceWithLaunch = { launch ->
                    nav.replace(launch?.let { playerNavigator.getPlayerDest(it) } ?: detailsNavigator.getDetailsDest(destination.animeId))
                },
                observeContinueWatching = get(),
                resolveContinueWatchingLaunch = resolveContinueWatchingLaunch::invoke,
                resolveRequestedPlayback = {
                    resolveRequestedPlayback(
                        animeId = destination.animeId,
                        episode = destination.episode,
                        player = destination.player,
                        dubbing = destination.dubbing,
                        positionMs = (destination.positionSeconds ?: 0L) * 1_000L,
                    )
                },
                settingsStore = get(),
            )
        }
    }
    factory { HomeNavigator() }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        HomeRecommendationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            getCachedHomeFeed = get(),
            settingsStore = get(),
            analytics = get(),
        )
    }
    single<IHomeNavigator> { get<HomeNavigator>() }
    factory<DeepLinkResolver>(named("FeatureHomePresentation.bindContinueWatchingDeepLinkResolver")) { get<ContinueWatchingDeepLinkResolver>() }
}
