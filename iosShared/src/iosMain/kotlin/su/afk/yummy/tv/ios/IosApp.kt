package su.afk.yummy.tv.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import io.ktor.client.HttpClient
import org.koin.core.Koin
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailFetcher
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailKeyer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.ios.di.iosMainArchitectureModules

@Composable
fun IosApp() {
    val koinApp = remember {
        koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules())
        }.also { app ->
            initIosServices(app.koin)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            koinApp.close()
        }
    }
    val mainGraph = remember(koinApp) { koinApp.koin.get<MobileMainGraph>() }
    CompositionLocalProvider(LocalAppKoin provides koinApp.koin) {
        mainGraph.MainGraph()
    }
}

private fun initIosServices(koin: Koin) {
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
