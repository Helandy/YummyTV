package su.afk.yummy.tv.ios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.analytics.ios.IosAnalyticsInitializer
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.featuretoggle.ios.IosFeatureToggleInitializer
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.platformactions.IosToastBus
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailFetcher
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailKeyer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.ios.di.iosMainArchitectureModules
import su.afk.yummy.tv.ios.episodepush.IosEpisodePushBridge
import su.afk.yummy.tv.ios.episodepush.IosEpisodePushRunner
import su.afk.yummy.tv.ios.outbox.IosPendingMutationSyncScheduler

@Composable
fun IosApp(
    bridges: IosPlatformBridges = IosPlatformBridges.NoOp,
) {
    val koinApp = remember(bridges) {
        koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules(bridges = bridges))
        }.also { app ->
            initIosServices(app.koin)
        }
    }
    DisposableEffect(koinApp) {
        val featureToggleInitializer = koinApp.koin.get<IosFeatureToggleInitializer>()
        val mutationScheduler = koinApp.koin.get<IosPendingMutationSyncScheduler>()
        val episodePushRunner = koinApp.koin.get<IosEpisodePushRunner>()
        val ioScope = koinApp.koin.get<CoroutineScope>(named("IoApplicationScope"))
        IosEpisodePushBridge.attach(episodePushRunner, ioScope)
        IosLifecycleBridge.setOnForegroundRefresh {
            featureToggleInitializer.refresh()
            mutationScheduler.scheduleFlush()
            ioScope.launch { episodePushRunner.runIfDue() }
        }
        onDispose {
            IosLifecycleBridge.setOnForegroundRefresh(null)
            IosEpisodePushBridge.detach()
            koinApp.close()
        }
    }
    val mainGraph = remember(koinApp) { koinApp.koin.get<MobileMainGraph>() }
    val navManager = remember(koinApp) { koinApp.koin.get<INavigationManager>() }

    LaunchedEffect(navManager) {
        IosDeepLinkBridge.incomingUrls.collect { rawUrl ->
            IosDeepLinkBridge.consumeReplay()
            parseIosDeepLink(rawUrl)?.let(navManager::navigate)
        }
    }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        IosToastBus.messages.collectLatest { message ->
            toastMessage = message
            delay(TOAST_DURATION_MS)
            toastMessage = null
        }
    }

    CompositionLocalProvider(LocalAppKoin provides koinApp.koin) {
        Box(modifier = Modifier.fillMaxSize()) {
            mainGraph.MainGraph()
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
            ) {
                toastMessage?.let { text ->
                    Box(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.inverseSurface,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                        )
                    }
                }
            }
        }
    }
}

private const val TOAST_DURATION_MS = 2_500L

private fun initIosServices(koin: Koin) {
    koin.get<IosAnalyticsInitializer>().initialize(IosBuildInfo.APPMETRICA_API_KEY)
    koin.get<IosFeatureToggleInitializer>().initialize(IosBuildInfo.VARIOQUB_CLIENT_ID)
    koin.get<IosPendingMutationSyncScheduler>().startObserving()
    koin.getAll<PosterMirrorFallbackInitializer>().forEach { it.register() }
    val imageHttpClient = koin.get<HttpClient>(named("ImageHttpClient"))
    val thumbnailResolver = koin.get<EpisodeThumbnailResolver>()
    val thumbnailCacheIO = koin.get<KodikThumbnailCacheIO>()
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .components {
                add(EpisodeThumbnailKeyer())
                add(EpisodeThumbnailFetcher.Factory(thumbnailResolver, thumbnailCacheIO))
                add(KtorNetworkFetcherFactory(httpClient = { imageHttpClient }))
            }
            .build()
    }
}
