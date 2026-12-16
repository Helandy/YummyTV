package su.afk.yummy.tv.di.source.animebesst.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.animebesst.data.network.AnimebesstApi
import su.afk.yummy.tv.source.animebesst.data.repository.AnimebesstRepositoryImpl
import su.afk.yummy.tv.source.animebesst.data.source.AndroidAnimebesstMessages
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstExtraStreamRepository
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstExtraVideoRepository
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstMessages
import su.afk.yummy.tv.source.animebesst.domain.repository.AnimebesstRepository

val sourceAnimebesstDataModule = module {
    factory { AnimebesstApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AnimebesstRepositoryImpl(api = get()) }
    factory { AnimebesstExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AnimebesstExtraVideoRepository(findAvailability = get()) }
    factory { AndroidAnimebesstMessages(context = get()) }
    single<AnimebesstRepository> { get<AnimebesstRepositoryImpl>() }
    factory<AnimebesstMessages> { get<AndroidAnimebesstMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnimebesstData.bindExtraVideoRepository")) { get<AnimebesstExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnimebesstData.bindExtraStreamRepository")) { get<AnimebesstExtraStreamRepository>() }
}
