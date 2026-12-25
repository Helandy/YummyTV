package su.afk.yummy.tv.di.source.alloha.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.alloha.data.extractor.AllohaPlatformEnvironment
import su.afk.yummy.tv.source.alloha.data.extractor.IosAllohaExtractor
import su.afk.yummy.tv.source.alloha.data.extractor.IosAllohaPlatformEnvironment

val sourceAllohaDataModule = module {
    single<AllohaPlatformEnvironment> { IosAllohaPlatformEnvironment() }
    single { IosAllohaExtractor(httpClient = get(), analyticsTracker = get(), environment = get()) }
    factory<PlayerStreamExtractor>(named("SourceAllohaData.bindAllohaExtractor")) { get<IosAllohaExtractor>() }
}
