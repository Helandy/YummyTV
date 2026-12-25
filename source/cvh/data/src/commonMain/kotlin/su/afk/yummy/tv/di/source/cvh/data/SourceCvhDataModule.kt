package su.afk.yummy.tv.di.source.cvh.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.cvh.data.extractor.CvhExtractor
import su.afk.yummy.tv.source.cvh.data.source.CvhExtraStreamRepository
import su.afk.yummy.tv.source.cvh.data.source.CvhExtraVideoRepository

val sourceCvhDataModule = module {
    factory { CvhExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory { CvhExtraVideoRepository(findAvailability = get()) }
    factory { CvhExtraStreamRepository(extractor = get()) }
    factory<PlayerStreamExtractor>(named("SourceCvhData.bindCvhExtractor")) { get<CvhExtractor>() }
    factory<ExtraVideoRepository>(named("SourceCvhData.bindExtraVideoRepository")) { get<CvhExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceCvhData.bindExtraStreamRepository")) { get<CvhExtraStreamRepository>() }
}
