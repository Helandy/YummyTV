package su.afk.yummy.tv.di.source.anidub.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anidub.data.network.AniDubApi
import su.afk.yummy.tv.source.anidub.data.repository.AniDubRepositoryImpl
import su.afk.yummy.tv.source.anidub.data.source.AndroidAniDubMessages
import su.afk.yummy.tv.source.anidub.data.source.AniDubExtraStreamRepository
import su.afk.yummy.tv.source.anidub.data.source.AniDubExtraVideoRepository
import su.afk.yummy.tv.source.anidub.data.source.AniDubMessages
import su.afk.yummy.tv.source.anidub.domain.repository.AniDubRepository

val sourceAnidubDataModule = module {
    factory { AniDubApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AniDubRepositoryImpl(api = get(), userAgents = get()) }
    factory { AniDubExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AniDubExtraVideoRepository(findAvailability = get()) }
    factory { AndroidAniDubMessages(context = get()) }
    single<AniDubRepository> { get<AniDubRepositoryImpl>() }
    factory<AniDubMessages> { get<AndroidAniDubMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnidubData.bindExtraVideoRepository")) { get<AniDubExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnidubData.bindExtraStreamRepository")) { get<AniDubExtraStreamRepository>() }
}
