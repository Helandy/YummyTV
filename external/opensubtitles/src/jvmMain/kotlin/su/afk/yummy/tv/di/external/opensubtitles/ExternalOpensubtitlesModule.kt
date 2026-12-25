package su.afk.yummy.tv.di.external.opensubtitles

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.external.opensubtitles.source.StremioOpenSubtitlesRepository

val externalOpensubtitlesModule = module {
    single {
        StremioOpenSubtitlesRepository(
            cacheDir = get<AppDirectories>().cacheDir.resolve("opensubtitles"),
            httpClient = get(named("UnauthenticatedJsonClient")),
        )
    }
    single<OpenSubtitlesRepository>(named("ExternalOpensubtitles.bindOpenSubtitlesRepository")) { get<StremioOpenSubtitlesRepository>() }
}
