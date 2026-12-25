package su.afk.yummy.tv.di.external.opensubtitles

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.external.opensubtitles.source.StremioOpenSubtitlesRepository

actual val externalOpensubtitlesModule: Module = module {
    single {
        StremioOpenSubtitlesRepository(
            cacheDirPath = get<AppDirectories>().cacheDir.resolve("opensubtitles").absolutePath,
            httpClient = get(named("UnauthenticatedJsonClient")),
        )
    }
    single<OpenSubtitlesRepository>(named("ExternalOpensubtitles.bindOpenSubtitlesRepository")) {
        get<StremioOpenSubtitlesRepository>()
    }
}
