package su.afk.yummy.tv.di.source.anime4k.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.repository.AvailabilityAnime4kRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraVideoRepository
import su.afk.yummy.tv.source.anime4k.domain.repository.Anime4kRepository

val sourceAnime4kDataModule = module {
    platformBindings()
    single { AvailabilityAnime4kRepository(findSourceAvailability = get()) }
    factory { Anime4kExtraStreamRepository(resolveStreams = get(), featureGate = get(), messages = get()) }
    factory { Anime4kExtraVideoRepository(getTitle = get(), featureGate = get()) }
    single<Anime4kRepository> { get<AvailabilityAnime4kRepository>() }
    factory<ExtraVideoRepository>(named("SourceAnime4kData.bindExtraVideoRepository")) {
        get<Anime4kExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceAnime4kData.bindExtraStreamRepository")) {
        get<Anime4kExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
