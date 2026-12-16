package su.afk.yummy.tv.di.source.alloha.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.alloha.data.extractor.AllohaExtractor

val sourceAllohaDataModule = module {
    single { AllohaExtractor(analyticsTracker = get(), httpClient = get(named("AllohaOkHttp"))) }
    factory<PlayerStreamExtractor>(named("SourceAllohaData.bindAllohaExtractor")) { get<AllohaExtractor>() }
}
