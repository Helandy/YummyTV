package su.afk.yummy.tv.android.image.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer

@Module
@InstallIn(SingletonComponent::class)
interface PosterMirrorFallbackModule {
    @Multibinds
    fun bindPosterMirrorFallbackInitializers(): Set<PosterMirrorFallbackInitializer>
}
