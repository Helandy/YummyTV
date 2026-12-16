package su.afk.yummy.tv.di.source.cvh.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.cvh.data.extractor.CvhExtractor

val sourceCvhDataModule = module {
    factory { CvhExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceCvhData.bindCvhExtractor")) { get<CvhExtractor>() }
}
