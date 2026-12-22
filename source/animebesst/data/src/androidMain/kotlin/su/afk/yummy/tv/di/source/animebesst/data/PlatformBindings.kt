package su.afk.yummy.tv.di.source.animebesst.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.animebesst.data.source.AndroidAnimebesstMessages
import su.afk.yummy.tv.source.animebesst.data.source.AnimebesstMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAnimebesstMessages(context = get()) }
    factory<AnimebesstMessages> { get<AndroidAnimebesstMessages>() }
}
