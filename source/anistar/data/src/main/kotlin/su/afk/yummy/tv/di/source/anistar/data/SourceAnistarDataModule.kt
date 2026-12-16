package su.afk.yummy.tv.di.source.anistar.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anistar.data.network.AnistarApi
import su.afk.yummy.tv.source.anistar.data.repository.AnistarRepositoryImpl
import su.afk.yummy.tv.source.anistar.data.source.AndroidAnistarMessages
import su.afk.yummy.tv.source.anistar.data.source.AnistarExtraStreamRepository
import su.afk.yummy.tv.source.anistar.data.source.AnistarExtraVideoRepository
import su.afk.yummy.tv.source.anistar.data.source.AnistarMessages
import su.afk.yummy.tv.source.anistar.domain.repository.AnistarRepository

val sourceAnistarDataModule = module {
    factory { AnistarApi(
            client = get(named("UnauthenticatedJsonClient")),
            staticMirrorAvailabilitySources = getAll<StaticMirrorAvailabilitySource>().toSet(),
        ) }
    single { AnistarRepositoryImpl(api = get()) }
    factory { AnistarExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AnistarExtraVideoRepository(findAvailability = get(), getEpisodes = get()) }
    factory { AndroidAnistarMessages(context = get()) }
    single<AnistarRepository> { get<AnistarRepositoryImpl>() }
    factory<AnistarMessages> { get<AndroidAnistarMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnistarData.bindExtraVideoRepository")) { get<AnistarExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnistarData.bindExtraStreamRepository")) { get<AnistarExtraStreamRepository>() }
}
