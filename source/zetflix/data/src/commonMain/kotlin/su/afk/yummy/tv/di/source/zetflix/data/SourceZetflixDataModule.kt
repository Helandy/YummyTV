package su.afk.yummy.tv.di.source.zetflix.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.zetflix.data.repository.ZetflixRepositoryImpl
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixExtraStreamRepository
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixExtraVideoRepository
import su.afk.yummy.tv.source.zetflix.domain.repository.ZetflixRepository

internal expect fun Module.platformBindings()

val sourceZetflixDataModule = module {
    platformBindings()
    factory { ZetflixRepositoryImpl(client = get(named("UnauthenticatedJsonClient")), browser = get()) }
    factory { ZetflixExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { ZetflixExtraVideoRepository(findAvailability = get()) }
    single<ZetflixRepository> { get<ZetflixRepositoryImpl>() }
    factory<ExtraVideoRepository>(named("SourceZetflixData.bindExtraVideoRepository")) {
        get<ZetflixExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceZetflixData.bindExtraStreamRepository")) {
        get<ZetflixExtraStreamRepository>()
    }
}
