package su.afk.yummy.tv.di.feature.player.desktop

import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.feature.player.desktop.engine.DesktopPlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackViewModel
import su.afk.yummy.tv.feature.player.handler.DesktopProgressHandler
import su.afk.yummy.tv.source.dreamerscast.DreamerscastResolver

fun desktopPlaybackModule() = module {
    factory { DesktopProgressHandler(get()) }
    single<PlaybackEngine> { DesktopPlaybackEngine() } onClose { it?.close() }
    factory {
        val options = get<ClientSettingsRepository>().state.value
        DreamerscastResolver(get(), options.mirrorBaseUrl, options.mirrorHeaderName, options.mirrorToken)
    }
    factory { (scope: CoroutineScope, url: String, onChange: (String) -> Unit, openMedia: (String) -> Unit) ->
        PlaybackViewModel(
            engine = get(),
            resolver = { get<DreamerscastResolver>() },
            resolve = get(),
            sources = get(),
            bridge = get(),
            release = get(),
            scope = scope,
            initialUrl = url,
            onUrlChange = onChange,
            openMedia = openMedia,
            openSubtitles = getOrNull(),
        )
    }
}
