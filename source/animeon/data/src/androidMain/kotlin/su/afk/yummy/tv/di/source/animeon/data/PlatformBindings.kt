package su.afk.yummy.tv.di.source.animeon.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.animeon.data.source.AndroidAnimeOnMessages
import su.afk.yummy.tv.source.animeon.data.source.AnimeOnMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAnimeOnMessages(context = get()) }
    factory<AnimeOnMessages> { get<AndroidAnimeOnMessages>() }
}
