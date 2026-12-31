package su.afk.yummy.tv.android.image

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.network.okHttpKtorClient
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailFetcher
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailKeyer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings

/**
 * Собирает и устанавливает singleton Coil [ImageLoader]: размер дискового кэша фиксирован
 * ([DISK_CACHE_BYTES]), memory cache урезаем на low-RAM устройствах, плюс регистрируем кастомные
 * компоненты — fetcher/keyer превью серий и Ktor network fetcher поверх общего OkHttpClient приложения.
 * Превью серий читаются/пишутся не в этот кэш, а в собственный маленький [DiskCache] через
 * [KodikThumbnailCacheIO] (см. su.afk.yummy.tv.core.utils.kodik.di.KodikNetworkModule).
 */

class CoilImageLoaderInstaller(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val interfaceModePreferences: AppInterfaceModePreferences,
    private val episodeThumbnailResolver: EpisodeThumbnailResolver,
    private val kodikThumbnailCacheIO: KodikThumbnailCacheIO,
    private val logRecordingSettings: AppLogRecordingSettings,
    private val analyticsTracker: AnalyticsTracker,
) {

    @OptIn(ExperimentalCoilApi::class)
    fun install() {
        val memoryCachePercent =
            if (isLowRamDevice()) LOW_RAM_MEMORY_CACHE_PERCENT else MEMORY_CACHE_PERCENT

        SingletonImageLoader.setSafe {
            // Общий пул соединений и DNS с API-клиентом; картинки кэширует сам Coil, поэтому без таймаутов Ktor.
            val imageHttpClient = okHttpKtorClient(okHttpClient)
            // Лоадер собирается лениво, на первой картинке — интерфейс к этому моменту уже выбран.
            // На ТВ crossfade выключен: анимация на каждой карточке грида стоит кадров на слабых
            // приставках, а при DPAD-скролле её всё равно не видно.
            val isTvInterface = interfaceModePreferences.selectedMode == AppInterfaceMode.TV
            ImageLoader.Builder(it)
                .logger(CoilErrorLogger(logRecordingSettings, analyticsTracker))
                .crossfade(!isTvInterface)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(context, memoryCachePercent)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(context.cacheDir.resolve(IMAGE_CACHE_DIR_NAME))
                        .maxSizeBytes(DISK_CACHE_BYTES)
                        .build()
                }
                .components {
                    add(YaniStaticHostMapper())
                    add(EpisodeThumbnailKeyer())
                    add(EpisodeThumbnailFetcher.Factory(episodeThumbnailResolver, kodikThumbnailCacheIO))
                    add(
                        KtorNetworkFetcherFactory(
                            httpClient = { imageHttpClient },
                            cacheStrategy = {
                                StaticAssetCacheStrategy(
                                    staticPrefixes = {
                                        StaticMirrorAuthConfig.baseUrls.map { base -> "${base.trimEnd('/')}/static/" }
                                    },
                                )
                            },
                        ),
                    )
                    // yani отдаёт картинки новостей только в AVIF. Системный декодер на части ТВ-приставок
                    // (Google TV Streamer) уходит в аппаратный AV1-кодек: ~3 с на картинку, а кадры
                    // 1919x1079 не декодируются вовсе. Программный декод через libavif + dav1d.
                    add(AvifImageDecoder.Factory())
                    // Анимированный WebP (декор аватарки): платформенный декодер с API 28, ниже виден первый кадр.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AnimatedImageDecoder.Factory())
                }
                .build()
        }
    }

    private fun isLowRamDevice(): Boolean =
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true

    private companion object {
        const val IMAGE_CACHE_DIR_NAME = "image_cache"
        const val DISK_CACHE_BYTES = 100L * 1024L * 1024L
        const val MEMORY_CACHE_PERCENT = 0.15
        const val LOW_RAM_MEMORY_CACHE_PERCENT = 0.10
    }
}
