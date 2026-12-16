package su.afk.yummy.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.desktop.resources.Res
import su.afk.yummy.desktop.resources.library_completed
import su.afk.yummy.desktop.resources.library_dropped
import su.afk.yummy.desktop.resources.library_planned
import su.afk.yummy.desktop.resources.library_postponed
import su.afk.yummy.desktop.resources.library_watching
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.account.model.UserAnimeList

internal fun AnimeVideo.isDirectStream(): Boolean {
    val url = iframeUrl.lowercase()
    return url.endsWith(".m3u8") ||
        url.endsWith(".mp4") ||
        url.contains(".m3u8?") ||
        url.contains(".mp4?") ||
        url.startsWith("dreamerscast://")
}

internal fun UserAnimeList.labelRes(): StringResource = when (this) {
    UserAnimeList.WATCHING -> Res.string.library_watching
    UserAnimeList.PLANNED -> Res.string.library_planned
    UserAnimeList.COMPLETED -> Res.string.library_completed
    UserAnimeList.DROPPED -> Res.string.library_dropped
    UserAnimeList.POSTPONED -> Res.string.library_postponed
}
