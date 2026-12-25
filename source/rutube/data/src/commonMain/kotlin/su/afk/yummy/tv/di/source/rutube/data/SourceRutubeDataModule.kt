package su.afk.yummy.tv.di.source.rutube.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.rutube.data.extractor.RutubeExtractor

val sourceRutubeDataModule = module {
    factory { RutubeExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceRutubeData.bindRutubeExtractor")) { get<RutubeExtractor>() }
}
