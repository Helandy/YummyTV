package su.afk.yummy.tv.di.source.animeon.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.animeon.data.network.AnimeOnApi
import su.afk.yummy.tv.source.animeon.data.repository.AnimeOnRepositoryImpl
import su.afk.yummy.tv.source.animeon.data.source.AndroidAnimeOnMessages
import su.afk.yummy.tv.source.animeon.data.source.AnimeOnExtraStreamRepository
import su.afk.yummy.tv.source.animeon.data.source.AnimeOnExtraVideoRepository
import su.afk.yummy.tv.source.animeon.data.source.AnimeOnMessages
import su.afk.yummy.tv.source.animeon.domain.repository.AnimeOnRepository

val sourceAnimeonDataModule = module {
    factory { AnimeOnApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AnimeOnRepositoryImpl(api = get(), ashdi = get(), fenix = get(), moon = get()) }
    factory { AnimeOnExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AnimeOnExtraVideoRepository(findAvailability = get()) }
    factory { AndroidAnimeOnMessages(context = get()) }
    single<AnimeOnRepository> { get<AnimeOnRepositoryImpl>() }
    factory<AnimeOnMessages> { get<AndroidAnimeOnMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnimeonData.bindExtraVideoRepository")) { get<AnimeOnExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnimeonData.bindExtraStreamRepository")) { get<AnimeOnExtraStreamRepository>() }
}
