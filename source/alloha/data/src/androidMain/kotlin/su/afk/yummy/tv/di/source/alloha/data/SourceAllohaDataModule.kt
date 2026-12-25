package su.afk.yummy.tv.di.source.alloha.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.alloha.data.extractor.AllohaExtractor
import su.afk.yummy.tv.source.alloha.data.extractor.AllohaPlatformEnvironment
import su.afk.yummy.tv.source.alloha.data.extractor.AndroidAllohaPlatformEnvironment

val sourceAllohaDataModule = module {
    single<AllohaPlatformEnvironment> { AndroidAllohaPlatformEnvironment(context = get()) }
    single { AllohaExtractor(analyticsTracker = get(), httpClient = get(named("AllohaOkHttp")), environment = get()) }
    factory<PlayerStreamExtractor>(named("SourceAllohaData.bindAllohaExtractor")) { get<AllohaExtractor>() }
}
