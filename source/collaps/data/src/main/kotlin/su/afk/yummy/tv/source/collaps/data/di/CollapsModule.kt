package su.afk.yummy.tv.source.collaps.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.collaps.data.repository.CollapsRepositoryImpl
import su.afk.yummy.tv.source.collaps.data.source.AndroidCollapsMessages
import su.afk.yummy.tv.source.collaps.data.source.CollapsExtraStreamRepository
import su.afk.yummy.tv.source.collaps.data.source.CollapsExtraVideoRepository
import su.afk.yummy.tv.source.collaps.data.source.CollapsMessages
import su.afk.yummy.tv.source.collaps.data.utils.AndroidCollapsCodecSupport
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport
import su.afk.yummy.tv.source.collaps.domain.repository.CollapsRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface CollapsModule {

    @Binds
    @Singleton
    fun bindCollapsRepository(impl: CollapsRepositoryImpl): CollapsRepository

    @Binds
    @Singleton
    fun bindCodecSupport(impl: AndroidCollapsCodecSupport): CollapsCodecSupport

    @Binds
    fun bindMessages(impl: AndroidCollapsMessages): CollapsMessages

    @Binds
    @IntoSet
    fun bindExtraVideoRepository(impl: CollapsExtraVideoRepository): ExtraVideoRepository

    @Binds
    @IntoSet
    fun bindExtraStreamRepository(impl: CollapsExtraStreamRepository): ExtraStreamRepository
}
