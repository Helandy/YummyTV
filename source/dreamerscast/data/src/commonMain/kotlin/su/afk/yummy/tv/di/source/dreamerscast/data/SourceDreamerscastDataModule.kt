package su.afk.yummy.tv.di.source.dreamerscast.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.dreamerscast.data.network.DreamerscastApi
import su.afk.yummy.tv.source.dreamerscast.data.repository.DreamerscastRepositoryImpl
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastExtraStreamRepository
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastExtraVideoRepository
import su.afk.yummy.tv.source.dreamerscast.domain.repository.DreamerscastRepository

val sourceDreamerscastDataModule = module {
    platformBindings()
    factory { DreamerscastApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { DreamerscastRepositoryImpl(api = get()) }
    factory { DreamerscastExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { DreamerscastExtraVideoRepository(findAvailability = get()) }
    single<DreamerscastRepository> { get<DreamerscastRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceDreamerscastData.bindExtraVideoRepository")) {
        get<DreamerscastExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceDreamerscastData.bindExtraStreamRepository")) {
        get<DreamerscastExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
