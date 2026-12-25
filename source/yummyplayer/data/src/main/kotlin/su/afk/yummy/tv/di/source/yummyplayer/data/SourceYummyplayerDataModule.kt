package su.afk.yummy.tv.di.source.yummyplayer.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.yummyplayer.data.extractor.YummyPlayerExtractor

val sourceYummyplayerDataModule = module {
    single { YummyPlayerExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    single<PlayerStreamExtractor>(named("SourceYummyplayerData.bindYummyPlayerExtractor")) {
        get<YummyPlayerExtractor>()
    }
}
