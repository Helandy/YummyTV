package su.afk.yummy.tv.di.source.amedia.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.amedia.data.network.AmediaApi
import su.afk.yummy.tv.source.amedia.data.repository.AmediaRepositoryImpl
import su.afk.yummy.tv.source.amedia.data.source.AmediaExtraStreamRepository
import su.afk.yummy.tv.source.amedia.data.source.AmediaExtraVideoRepository
import su.afk.yummy.tv.source.amedia.data.source.AmediaMessages
import su.afk.yummy.tv.source.amedia.data.source.AndroidAmediaMessages
import su.afk.yummy.tv.source.amedia.domain.repository.AmediaRepository

val sourceAmediaDataModule = module {
    factory { AmediaApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AmediaRepositoryImpl(api = get()) }
    factory { AmediaExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AmediaExtraVideoRepository(findAvailability = get(), getEpisodes = get()) }
    factory { AndroidAmediaMessages(context = get()) }
    single<AmediaRepository> { get<AmediaRepositoryImpl>() }
    factory<AmediaMessages> { get<AndroidAmediaMessages>() }
    factory<ExtraVideoRepository>(named("SourceAmediaData.bindExtraVideoRepository")) { get<AmediaExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAmediaData.bindExtraStreamRepository")) { get<AmediaExtraStreamRepository>() }
}
