package su.afk.yummy.tv.di.source.vk.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.source.vk.data.extractor.VkExtractor

val sourceVkDataModule = module {
    factory { VkExtractor(httpClient = get(), analyticsTracker = get(), userAgents = get()) }
    factory<PlayerStreamExtractor>(named("SourceVkData.bindVkExtractor")) { get<VkExtractor>() }
}
