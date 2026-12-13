package su.afk.yummy.tv.external.opensubtitles.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.external.opensubtitles.source.StremioOpenSubtitlesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface OpenSubtitlesModule {

    @Binds
    @IntoSet
    @Singleton
    fun bindOpenSubtitlesRepository(impl: StremioOpenSubtitlesRepository): OpenSubtitlesRepository
}
