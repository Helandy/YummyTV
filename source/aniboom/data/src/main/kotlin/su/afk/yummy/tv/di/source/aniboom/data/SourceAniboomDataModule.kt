package su.afk.yummy.tv.di.source.aniboom.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.aniboom.data.network.AniboomApi
import su.afk.yummy.tv.source.aniboom.data.repository.AniboomRepositoryImpl
import su.afk.yummy.tv.source.aniboom.data.source.AndroidAniboomMessages
import su.afk.yummy.tv.source.aniboom.data.source.AniboomExtraStreamRepository
import su.afk.yummy.tv.source.aniboom.data.source.AniboomExtraVideoRepository
import su.afk.yummy.tv.source.aniboom.data.source.AniboomMessages
import su.afk.yummy.tv.source.aniboom.domain.repository.AniboomRepository

val sourceAniboomDataModule = module {
    factory { AniboomApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AniboomRepositoryImpl(api = get()) }
    factory { AniboomExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AniboomExtraVideoRepository(findAvailability = get()) }
    factory { AndroidAniboomMessages(context = get()) }
    single<AniboomRepository> { get<AniboomRepositoryImpl>() }
    factory<AniboomMessages> { get<AndroidAniboomMessages>() }
    factory<ExtraVideoRepository>(named("SourceAniboomData.bindExtraVideoRepository")) { get<AniboomExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAniboomData.bindExtraStreamRepository")) { get<AniboomExtraStreamRepository>() }
}
