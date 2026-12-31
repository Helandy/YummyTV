package su.afk.yummy.tv.di.source.animevost.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.animevost.data.network.AnimevostApi
import su.afk.yummy.tv.source.animevost.data.repository.AnimevostRepositoryImpl
import su.afk.yummy.tv.source.animevost.data.source.AnimevostExtraStreamRepository
import su.afk.yummy.tv.source.animevost.data.source.AnimevostExtraVideoRepository
import su.afk.yummy.tv.source.animevost.domain.repository.AnimevostRepository

val sourceAnimevostDataModule = module {
    platformBindings()
    factory { AnimevostApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AnimevostRepositoryImpl(api = get()) }
    factory { AnimevostExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AnimevostExtraVideoRepository(findAvailability = get()) }
    single<AnimevostRepository> { get<AnimevostRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceAnimevostData.bindExtraVideoRepository")) {
        get<AnimevostExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceAnimevostData.bindExtraStreamRepository")) {
        get<AnimevostExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
