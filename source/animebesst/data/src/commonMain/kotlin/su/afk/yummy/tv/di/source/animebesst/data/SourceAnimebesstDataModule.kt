package su.afk.yummy.tv.di.source.animebesst.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.animebesst.data.network.AnimebesstApi
import su.afk.yummy.tv.source.animebesst.data.repository.AnimebesstRepositoryImpl
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstExtraStreamRepository
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstExtraVideoRepository
import su.afk.yummy.tv.source.animebesst.domain.repository.AnimebesstRepository

val sourceAnimebesstDataModule = module {
    platformBindings()
    factory { AnimebesstApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AnimebesstRepositoryImpl(api = get()) }
    factory { AnimebesstExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AnimebesstExtraVideoRepository(findAvailability = get()) }
    single<AnimebesstRepository> { get<AnimebesstRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceAnimebesstData.bindExtraVideoRepository")) {
        get<AnimebesstExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceAnimebesstData.bindExtraStreamRepository")) {
        get<AnimebesstExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
