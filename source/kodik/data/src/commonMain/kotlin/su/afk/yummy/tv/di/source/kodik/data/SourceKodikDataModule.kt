package su.afk.yummy.tv.di.source.kodik.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.kodik.data.extractor.KodikExtractor

val sourceKodikDataModule = module {
    single { KodikExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceKodikData.bindKodikExtractor")) { get<KodikExtractor>() }
}
