package su.afk.yummy.tv.di.source.movy.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.movy.data.source.MovyExtraStreamRepository
import su.afk.yummy.tv.source.movy.data.source.MovyExtraVideoRepository

val sourceMovyDataModule = module {
    platformBindings()
    factory { MovyExtraStreamRepository(httpClient = get()) }
    factory<ExtraVideoRepository>(named("SourceMovyData.bindExtraVideoRepository")) { get<MovyExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceMovyData.bindExtraStreamRepository")) {
        get<MovyExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
