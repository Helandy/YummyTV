package su.afk.yummy.tv.di.source.anilibria.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anilibria.data.network.AniLibriaApi
import su.afk.yummy.tv.source.anilibria.data.repository.AniLibriaRepositoryImpl
import su.afk.yummy.tv.source.anilibria.data.source.AndroidAniLibriaMessages
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaExtraStreamRepository
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaExtraVideoRepository
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaMessages
import su.afk.yummy.tv.source.anilibria.domain.repository.AniLibriaRepository

val sourceAnilibriaDataModule = module {
    factory { AniLibriaApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AniLibriaRepositoryImpl(api = get()) }
    factory { AniLibriaExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AniLibriaExtraVideoRepository(findAvailability = get()) }
    factory { AndroidAniLibriaMessages(context = get()) }
    single<AniLibriaRepository> { get<AniLibriaRepositoryImpl>() }
    factory<AniLibriaMessages> { get<AndroidAniLibriaMessages>() }
    factory<ExtraVideoRepository>(named("SourceAnilibriaData.bindExtraVideoRepository")) { get<AniLibriaExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceAnilibriaData.bindExtraStreamRepository")) { get<AniLibriaExtraStreamRepository>() }
}
