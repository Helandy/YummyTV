package su.afk.yummy.tv.di.external.opensubtitles

import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.external.opensubtitles.source.StremioOpenSubtitlesRepository

@OptIn(ExperimentalForeignApi::class)
private fun iosOpenSubtitlesCacheDirPath(): String {
    val base = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: "/tmp"
    return "$base/opensubtitles"
}

actual val externalOpensubtitlesModule: Module = module {
    single {
        StremioOpenSubtitlesRepository(
            cacheDirPath = iosOpenSubtitlesCacheDirPath(),
            httpClient = get(named("UnauthenticatedJsonClient")),
        )
    }
    single<OpenSubtitlesRepository>(named("ExternalOpensubtitles.bindOpenSubtitlesRepository")) {
        get<StremioOpenSubtitlesRepository>()
    }
}
