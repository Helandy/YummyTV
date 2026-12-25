package su.afk.yummy.tv.di.source.aksor.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.aksor.data.extractor.AksorExtractor

val sourceAksorDataModule = module {
    factory { AksorExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceAksorData.bindAksorExtractor")) { get<AksorExtractor>() }
}
