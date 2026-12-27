package su.afk.yummy.tv.di.feature.player.desktop

import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.feature.player.desktop.engine.DesktopPlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine

fun desktopPlaybackModule() = module {
    single<PlaybackEngine> { DesktopPlaybackEngine() } onClose { it?.close() }
}
