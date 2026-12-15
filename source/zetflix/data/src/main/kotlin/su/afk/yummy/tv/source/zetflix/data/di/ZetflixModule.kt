package su.afk.yummy.tv.source.zetflix.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.zetflix.data.repository.ZetflixRepositoryImpl
import su.afk.yummy.tv.source.zetflix.data.source.AndroidZetflixMessages
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixExtraStreamRepository
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixExtraVideoRepository
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixMessages
import su.afk.yummy.tv.source.zetflix.domain.repository.ZetflixRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface ZetflixModule {

    @Binds
    @Singleton
    fun bindZetflixRepository(impl: ZetflixRepositoryImpl): ZetflixRepository

    @Binds
    fun bindMessages(impl: AndroidZetflixMessages): ZetflixMessages

    @Binds
    @IntoSet
    fun bindExtraVideoRepository(impl: ZetflixExtraVideoRepository): ExtraVideoRepository

    @Binds
    @IntoSet
    fun bindExtraStreamRepository(impl: ZetflixExtraStreamRepository): ExtraStreamRepository
}
