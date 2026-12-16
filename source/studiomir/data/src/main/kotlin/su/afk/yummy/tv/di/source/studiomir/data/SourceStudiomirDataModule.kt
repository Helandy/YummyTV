package su.afk.yummy.tv.di.source.studiomir.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.studiomir.data.network.StudioMirApi
import su.afk.yummy.tv.source.studiomir.data.repository.StudioMirRepositoryImpl
import su.afk.yummy.tv.source.studiomir.data.source.AndroidStudioMirMessages
import su.afk.yummy.tv.source.studiomir.data.source.StudioMirExtraStreamRepository
import su.afk.yummy.tv.source.studiomir.data.source.StudioMirExtraVideoRepository
import su.afk.yummy.tv.source.studiomir.data.source.StudioMirMessages
import su.afk.yummy.tv.source.studiomir.domain.repository.StudioMirRepository

val sourceStudiomirDataModule = module {
    factory { StudioMirApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { StudioMirRepositoryImpl(api = get()) }
    factory { StudioMirExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { StudioMirExtraVideoRepository(findAvailability = get()) }
    factory { AndroidStudioMirMessages(context = get()) }
    single<StudioMirRepository> { get<StudioMirRepositoryImpl>() }
    factory<StudioMirMessages> { get<AndroidStudioMirMessages>() }
    factory<ExtraVideoRepository>(named("SourceStudiomirData.bindExtraVideoRepository")) { get<StudioMirExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceStudiomirData.bindExtraStreamRepository")) { get<StudioMirExtraStreamRepository>() }
}
