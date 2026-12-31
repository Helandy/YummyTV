package su.afk.yummy.tv.di.source.animeon.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.animeon.data.source.AnimeOnMessages
import su.afk.yummy.tv.source.animeon.data.source.DesktopAnimeOnMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAnimeOnMessages() }
    factory<AnimeOnMessages> { get<DesktopAnimeOnMessages>() }
}
