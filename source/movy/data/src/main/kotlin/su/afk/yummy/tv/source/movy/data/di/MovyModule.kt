package su.afk.yummy.tv.source.movy.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.movy.data.source.MovyExtraStreamRepository
import su.afk.yummy.tv.source.movy.data.source.MovyExtraVideoRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface MovyModule {

    @Binds
    @IntoSet
    fun bindExtraVideoRepository(impl: MovyExtraVideoRepository): ExtraVideoRepository

    @Binds
    @IntoSet
    fun bindExtraStreamRepository(impl: MovyExtraStreamRepository): ExtraStreamRepository
}
