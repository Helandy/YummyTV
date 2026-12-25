package su.afk.yummy.tv.di.external.tenrai

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.external.tenrai.source.TenraiEpisodeFlagsSource

val externalTenraiModule = module {
    factory { TenraiEpisodeFlagsSource(client = get(named("UnauthenticatedJsonClient"))) }
    single<EpisodeFlagsSource>(named("ExternalTenrai.bindEpisodeFlagsSource")) { get<TenraiEpisodeFlagsSource>() }
}
