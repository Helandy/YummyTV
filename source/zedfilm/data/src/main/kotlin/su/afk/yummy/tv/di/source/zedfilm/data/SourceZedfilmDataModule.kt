package su.afk.yummy.tv.di.source.zedfilm.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.zedfilm.data.extractor.ZedfilmExtractor

val sourceZedfilmDataModule = module {
    factory { ZedfilmExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceZedfilmData.bindZedfilmExtractor")) { get<ZedfilmExtractor>() }
}
