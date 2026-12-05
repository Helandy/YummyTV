package su.afk.yummy.tv.data.details.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository

/** Объявляет набор допустимо пустым: модули-источники могут отсутствовать (форк без них собирается как раньше). */
@Module
@InstallIn(SingletonComponent::class)
internal interface ExtraVideoRepositoriesModule {

    @Multibinds
    fun extraVideoRepositories(): Set<@JvmSuppressWildcards ExtraVideoRepository>

    /** Источник пометок филлер/рекап (`external/tenrai`) необязателен: без него пометки берутся из резерва на нашем API. */
    @Multibinds
    fun episodeFlagsSources(): Set<@JvmSuppressWildcards EpisodeFlagsSource>

    /** Источник метаданных TMDB из S3/CDN-зеркала (`external/s3mirror`) необязателен. */
    @Multibinds
    fun staticMirrorTmdbMetadataSources(): Set<@JvmSuppressWildcards StaticMirrorTmdbMetadataSource>
}
