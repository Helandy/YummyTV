package su.afk.yummy.tv.di.source.anime4k.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.di.Anime4kModule
import su.afk.yummy.tv.source.anime4k.data.flag.Anime4kFeatureGate
import su.afk.yummy.tv.source.anime4k.data.repository.AvailabilityAnime4kRepository
import su.afk.yummy.tv.source.anime4k.data.source.AndroidAnime4kMessages
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraStreamRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kExtraVideoRepository
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kMessages
import su.afk.yummy.tv.source.anime4k.domain.repository.Anime4kRepository

val sourceAnime4kDataModule = module {
    single { AvailabilityAnime4kRepository(findSourceAvailability = get()) }
    factory { Anime4kExtraStreamRepository(resolveStreams = get(), featureGate = get(), messages = get()) }
    factory { Anime4kExtraVideoRepository(getTitle = get(), featureGate = get()) }
    factory { AndroidAnime4kMessages(context = get()) }
    single<Anime4kRepository> { get<AvailabilityAnime4kRepository>() }
    factory<Anime4kMessages> { get<AndroidAnime4kMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnime4kData.bindExtraVideoRepository")) { get<Anime4kExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnime4kData.bindExtraStreamRepository")) { get<Anime4kExtraStreamRepository>() }
    single<Anime4kFeatureGate> { Anime4kModule.provideFeatureGate(featureToggleProvider = get()) }
}
