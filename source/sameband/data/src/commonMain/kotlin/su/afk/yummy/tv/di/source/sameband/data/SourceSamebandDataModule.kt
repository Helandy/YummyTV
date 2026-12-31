package su.afk.yummy.tv.di.source.sameband.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.sameband.data.network.SamebandApi
import su.afk.yummy.tv.source.sameband.data.repository.SamebandRepositoryImpl
import su.afk.yummy.tv.source.sameband.data.source.SamebandExtraStreamRepository
import su.afk.yummy.tv.source.sameband.data.source.SamebandExtraVideoRepository
import su.afk.yummy.tv.source.sameband.domain.repository.SamebandRepository

val sourceSamebandDataModule = module {
    platformBindings()
    factory { SamebandApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { SamebandRepositoryImpl(api = get(), userAgents = get()) }
    factory { SamebandExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { SamebandExtraVideoRepository(findAvailability = get(), listEpisodes = get()) }
    single<SamebandRepository> { get<SamebandRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceSamebandData.bindExtraVideoRepository")) {
        get<SamebandExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceSamebandData.bindExtraStreamRepository")) {
        get<SamebandExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
