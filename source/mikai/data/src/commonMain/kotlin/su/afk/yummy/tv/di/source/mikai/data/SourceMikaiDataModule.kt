package su.afk.yummy.tv.di.source.mikai.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.mikai.data.source.MikaiExtraStreamRepository
import su.afk.yummy.tv.source.mikai.data.source.MikaiExtraVideoRepository

val sourceMikaiDataModule = module {
    platformBindings()
    factory {
        MikaiExtraStreamRepository(
            resolveStreams = get(),
            resolveFenixStreams = get(),
            resolveMoonStreams = get(),
            messages = get(),
        )
    }
    factory { MikaiExtraVideoRepository(findAvailability = get(), messages = get()) }
    factory<ExtraVideoRepository>(named("SourceMikaiData.bindExtraVideoRepository")) {
        get<MikaiExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceMikaiData.bindExtraStreamRepository")) {
        get<MikaiExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
