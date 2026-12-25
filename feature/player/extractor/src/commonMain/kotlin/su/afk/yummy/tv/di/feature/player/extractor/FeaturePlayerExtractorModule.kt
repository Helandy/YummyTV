package su.afk.yummy.tv.di.feature.player.extractor

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.extractor.network.KtorPlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

val featurePlayerExtractorModule = module {
    single { KtorPlayerHttpClient(httpClient = get(named("PlayerResolveClient"))) }
    single<PlayerHttpClient> { get<KtorPlayerHttpClient>() }
}
