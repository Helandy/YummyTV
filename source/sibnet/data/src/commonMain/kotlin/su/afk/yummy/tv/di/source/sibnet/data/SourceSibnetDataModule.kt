package su.afk.yummy.tv.di.source.sibnet.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.sibnet.data.extractor.SibnetExtractor

val sourceSibnetDataModule = module {
    factory { SibnetExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceSibnetData.bindSibnetExtractor")) { get<SibnetExtractor>() }
}
