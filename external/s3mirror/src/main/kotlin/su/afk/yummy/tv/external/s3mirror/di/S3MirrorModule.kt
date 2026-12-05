package su.afk.yummy.tv.external.s3mirror.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.external.s3mirror.BuildConfig
import su.afk.yummy.tv.external.s3mirror.OkHttpS3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3AvailabilitySourceImpl
import su.afk.yummy.tv.external.s3mirror.S3CatalogSearchSourceImpl
import su.afk.yummy.tv.external.s3mirror.S3MirrorEndpointSelector
import su.afk.yummy.tv.external.s3mirror.S3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3MirrorRuntimeConfig
import su.afk.yummy.tv.external.s3mirror.S3PosterFallbackRegistrar
import su.afk.yummy.tv.external.s3mirror.S3TmdbMetadataSourceImpl
import su.afk.yummy.tv.external.s3mirror.S3YaniMirrorSourceImpl
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object S3MirrorModule {

    @Provides
    @Singleton
    fun provideS3MirrorRuntimeConfig(
        featureToggleProvider: FeatureToggleProvider,
    ): S3MirrorRuntimeConfig = S3MirrorRuntimeConfig(
        builtInBaseUrl = BuildConfig.S3_MIRROR_BASE_URL,
        featureToggleProvider = featureToggleProvider,
        builtInToken = BuildConfig.S3_MIRROR_TOKEN,
        builtInHeaderName = BuildConfig.S3_MIRROR_HEADER_NAME,
    )

    @Provides
    @Singleton
    fun provideS3MirrorEndpointSelector(
        runtimeConfig: S3MirrorRuntimeConfig,
    ): S3MirrorEndpointSelector = S3MirrorEndpointSelector(
        configuredBaseUrlsProvider = runtimeConfig::effectiveBaseUrls,
    )

    @Provides
    @Singleton
    fun provideS3MirrorHttpClient(
        okHttpClient: OkHttpClient,
        endpointSelector: S3MirrorEndpointSelector,
        runtimeConfig: S3MirrorRuntimeConfig,
    ): S3MirrorHttpClient = OkHttpS3MirrorHttpClient(
        callFactory = okHttpClient,
        endpointSelector = endpointSelector,
        headerNameProvider = runtimeConfig::effectiveHeaderName,
        tokenProvider = runtimeConfig::effectiveToken,
    )

    @Provides
    @IntoSet
    fun provideS3PosterFallbackInitializer(
        httpClient: S3MirrorHttpClient,
        runtimeConfig: S3MirrorRuntimeConfig,
        endpointSelector: S3MirrorEndpointSelector,
        featureToggleUpdateObserver: FeatureToggleUpdateObserver,
    ): PosterMirrorFallbackInitializer = S3PosterFallbackRegistrar(
        httpClient = httpClient,
        baseUrlsProvider = runtimeConfig::effectiveBaseUrls,
        preferFirst = BuildConfig.S3_POSTERS_FIRST.equals("true", ignoreCase = true),
        preferStillsFirst = BuildConfig.S3_STILLS_FIRST.equals("true", ignoreCase = true),
        headerNameProvider = runtimeConfig::effectiveHeaderName,
        tokenProvider = runtimeConfig::effectiveToken,
        onMirrorFailure = endpointSelector::markUnavailable,
        featureToggleUpdateObserver = featureToggleUpdateObserver,
    )

    @Provides
    @IntoSet
    fun provideS3TmdbMetadataSource(
        httpClient: S3MirrorHttpClient,
    ): StaticMirrorTmdbMetadataSource = S3TmdbMetadataSourceImpl(
        httpClient = httpClient,
    )

    @Provides
    @IntoSet
    fun provideS3YaniMirrorSource(
        httpClient: S3MirrorHttpClient,
    ): StaticMirrorYaniMirrorSource = S3YaniMirrorSourceImpl(
        httpClient = httpClient,
    )

    @Provides
    @IntoSet
    fun provideS3CatalogSearchSource(
        @ApplicationContext context: Context,
        httpClient: S3MirrorHttpClient,
    ): StaticMirrorCatalogSearchSource = S3CatalogSearchSourceImpl(
        httpClient = httpClient,
        cacheDir = File(context.filesDir, "s3mirror"),
    )

    @Provides
    @IntoSet
    fun provideS3AvailabilitySource(
        @ApplicationContext context: Context,
        httpClient: S3MirrorHttpClient,
    ): StaticMirrorAvailabilitySource = S3AvailabilitySourceImpl(
        httpClient = httpClient,
        cacheDir = File(context.filesDir, "s3mirror"),
    )
}
