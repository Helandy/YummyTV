package su.afk.yummy.tv.di.external.s3mirror

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.external.s3mirror.S3MirrorEndpointSelector
import su.afk.yummy.tv.external.s3mirror.S3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3MirrorRuntimeConfig
import su.afk.yummy.tv.external.s3mirror.di.S3MirrorModule

actual val externalS3mirrorModule: Module = module {
    single<S3MirrorRuntimeConfig> { S3MirrorModule.provideS3MirrorRuntimeConfig(featureToggleProvider = get()) }
    single<S3MirrorEndpointSelector> { S3MirrorModule.provideS3MirrorEndpointSelector(runtimeConfig = get()) }
    single<S3MirrorHttpClient> {
        S3MirrorModule.provideS3MirrorHttpClient(
            okHttpClient = get(),
            endpointSelector = get(),
            runtimeConfig = get(),
        )
    }
    factory<PosterMirrorFallbackInitializer>(named("ExternalS3mirror.provideS3PosterFallbackInitializer")) {
        S3MirrorModule.provideS3PosterFallbackInitializer(
            httpClient = get(),
            runtimeConfig = get(),
            endpointSelector = get(),
            featureToggleUpdateObserver = get(),
        )
    }
    factory<StaticMirrorTmdbMetadataSource>(named("ExternalS3mirror.provideS3TmdbMetadataSource")) {
        S3MirrorModule.provideS3TmdbMetadataSource(
            httpClient = get(),
        )
    }
    factory<StaticMirrorYaniMirrorSource>(named("ExternalS3mirror.provideS3YaniMirrorSource")) {
        S3MirrorModule.provideS3YaniMirrorSource(
            httpClient = get(),
        )
    }
    factory<StaticMirrorCatalogSearchSource>(named("ExternalS3mirror.provideS3CatalogSearchSource")) {
        S3MirrorModule.provideS3CatalogSearchSource(
            directories = get(),
            httpClient = get(),
        )
    }
    factory<StaticMirrorAvailabilitySource>(named("ExternalS3mirror.provideS3AvailabilitySource")) {
        S3MirrorModule.provideS3AvailabilitySource(
            directories = get(),
            httpClient = get(),
        )
    }
}
