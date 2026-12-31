package su.afk.yummy.tv.di.source.anilibria.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.anilibria.data.network.AniLibriaApi
import su.afk.yummy.tv.source.anilibria.data.repository.AniLibriaRepositoryImpl
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaExtraStreamRepository
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaExtraVideoRepository
import su.afk.yummy.tv.source.anilibria.domain.repository.AniLibriaRepository

val sourceAnilibriaDataModule = module {
    platformBindings()
    factory { AniLibriaApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { AniLibriaRepositoryImpl(api = get()) }
    factory { AniLibriaExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { AniLibriaExtraVideoRepository(findAvailability = get()) }
    single<AniLibriaRepository> { get<AniLibriaRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceAnilibriaData.bindExtraVideoRepository")) {
        get<AniLibriaExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceAnilibriaData.bindExtraStreamRepository")) {
        get<AniLibriaExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
