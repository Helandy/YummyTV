package su.afk.yummy.tv.di.source.collaps.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.collaps.data.network.CollapsApi
import su.afk.yummy.tv.source.collaps.data.repository.CollapsRepositoryImpl
import su.afk.yummy.tv.source.collaps.data.source.AndroidCollapsMessages
import su.afk.yummy.tv.source.collaps.data.source.CollapsExtraStreamRepository
import su.afk.yummy.tv.source.collaps.data.source.CollapsExtraVideoRepository
import su.afk.yummy.tv.source.collaps.data.source.CollapsMessages
import su.afk.yummy.tv.source.collaps.data.utils.AndroidCollapsCodecSupport
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport
import su.afk.yummy.tv.source.collaps.domain.repository.CollapsRepository

val sourceCollapsDataModule = module {
    factory { CollapsApi(
            client = get(named("UnauthenticatedJsonClient")),
            staticMirrorAvailabilitySources = getAll<StaticMirrorAvailabilitySource>().toSet(),
        ) }
    factory { CollapsRepositoryImpl(api = get(), codecSupport = get(), userAgents = get()) }
    factory { CollapsExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { CollapsExtraVideoRepository(findAvailability = get()) }
    factory { AndroidCollapsMessages(context = get()) }
    factory { AndroidCollapsCodecSupport() }
    single<CollapsRepository> { get<CollapsRepositoryImpl>() }
    single<CollapsCodecSupport> { get<AndroidCollapsCodecSupport>() }
    factory<CollapsMessages> { get<AndroidCollapsMessages>() }
    factory<ExtraVideoRepository>(named("SourceCollapsData.bindExtraVideoRepository")) { get<CollapsExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceCollapsData.bindExtraStreamRepository")) { get<CollapsExtraStreamRepository>() }
}
