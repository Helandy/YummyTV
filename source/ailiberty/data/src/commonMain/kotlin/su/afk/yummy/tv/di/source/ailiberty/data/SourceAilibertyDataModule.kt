package su.afk.yummy.tv.di.source.ailiberty.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.ailiberty.data.network.AiLibertyApi
import su.afk.yummy.tv.source.ailiberty.data.repository.AiLibertyRepositoryImpl
import su.afk.yummy.tv.source.ailiberty.data.source.AiLibertyExtraStreamRepository
import su.afk.yummy.tv.source.ailiberty.data.source.AiLibertyExtraVideoRepository
import su.afk.yummy.tv.source.ailiberty.domain.repository.AiLibertyRepository

val sourceAilibertyDataModule = module {
    platformBindings()
    factory { AiLibertyApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AiLibertyRepositoryImpl(api = get()) }
    factory { AiLibertyExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AiLibertyExtraVideoRepository(findAvailability = get()) }
    single<AiLibertyRepository> { get<AiLibertyRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceAilibertyData.bindExtraVideoRepository")) {
        get<AiLibertyExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceAilibertyData.bindExtraStreamRepository")) {
        get<AiLibertyExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
