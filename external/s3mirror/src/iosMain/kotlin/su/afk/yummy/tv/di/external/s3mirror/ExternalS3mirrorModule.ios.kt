package su.afk.yummy.tv.di.external.s3mirror

import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.external.s3mirror.BuildConfig
import su.afk.yummy.tv.external.s3mirror.KtorS3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3AvailabilitySourceImpl
import su.afk.yummy.tv.external.s3mirror.S3CatalogSearchSourceImpl
import su.afk.yummy.tv.external.s3mirror.S3MirrorEndpointSelector
import su.afk.yummy.tv.external.s3mirror.S3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3MirrorRuntimeConfig
import su.afk.yummy.tv.external.s3mirror.S3PosterFallbackRegistrar
import su.afk.yummy.tv.external.s3mirror.S3TmdbMetadataSourceImpl
import su.afk.yummy.tv.external.s3mirror.S3YaniMirrorSourceImpl

@OptIn(ExperimentalForeignApi::class)
private fun iosS3MirrorCacheDirPath(): String? {
    val base = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: return null
    return "$base/s3mirror"
}

actual val externalS3mirrorModule: Module = module {
    single<S3MirrorRuntimeConfig> {
        S3MirrorRuntimeConfig(
            builtInBaseUrl = BuildConfig.S3_MIRROR_BASE_URL,
            featureToggleProvider = get(),
            builtInToken = BuildConfig.S3_MIRROR_TOKEN,
            builtInHeaderName = BuildConfig.S3_MIRROR_HEADER_NAME,
        )
    }
    single<S3MirrorEndpointSelector> {
        val runtimeConfig = get<S3MirrorRuntimeConfig>()
        S3MirrorEndpointSelector(
            configuredBaseUrlsProvider = runtimeConfig::effectiveBaseUrls,
        )
    }
    single<S3MirrorHttpClient> {
        val runtimeConfig = get<S3MirrorRuntimeConfig>()
        KtorS3MirrorHttpClient(
            httpClient = get(),
            endpointSelector = get(),
            headerNameProvider = runtimeConfig::effectiveHeaderName,
            tokenProvider = runtimeConfig::effectiveToken,
        )
    }
    factory<PosterMirrorFallbackInitializer>(named("ExternalS3mirror.provideS3PosterFallbackInitializer")) {
        val runtimeConfig = get<S3MirrorRuntimeConfig>()
        val endpointSelector = get<S3MirrorEndpointSelector>()
        S3PosterFallbackRegistrar(
            httpClient = get(),
            baseUrlsProvider = runtimeConfig::effectiveBaseUrls,
            preferFirst = BuildConfig.S3_POSTERS_FIRST.equals("true", ignoreCase = true),
            preferStillsFirst = BuildConfig.S3_STILLS_FIRST.equals("true", ignoreCase = true),
            headerNameProvider = runtimeConfig::effectiveHeaderName,
            tokenProvider = runtimeConfig::effectiveToken,
            onMirrorFailure = endpointSelector::markUnavailable,
            featureToggleUpdateObserver = get(),
        )
    }
    factory<StaticMirrorTmdbMetadataSource>(named("ExternalS3mirror.provideS3TmdbMetadataSource")) {
        S3TmdbMetadataSourceImpl(httpClient = get())
    }
    factory<StaticMirrorYaniMirrorSource>(named("ExternalS3mirror.provideS3YaniMirrorSource")) {
        S3YaniMirrorSourceImpl(httpClient = get())
    }
    factory<StaticMirrorCatalogSearchSource>(named("ExternalS3mirror.provideS3CatalogSearchSource")) {
        S3CatalogSearchSourceImpl(
            httpClient = get(),
            cacheDirPath = iosS3MirrorCacheDirPath(),
        )
    }
    factory<StaticMirrorAvailabilitySource>(named("ExternalS3mirror.provideS3AvailabilitySource")) {
        S3AvailabilitySourceImpl(
            httpClient = get(),
            cacheDirPath = iosS3MirrorCacheDirPath(),
        )
    }
}
