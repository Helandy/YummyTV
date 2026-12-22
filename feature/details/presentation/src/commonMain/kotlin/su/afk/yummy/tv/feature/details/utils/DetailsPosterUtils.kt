package su.afk.yummy.tv.feature.details.utils

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimePoster
import su.afk.yummy.tv.core.model.anime.defaultUrl

internal fun AnimePoster.fullscreenUrl(): String? = defaultUrl()

/** Постер для плеера: средний размер, если есть, иначе ближайший доступный. */
internal fun AnimeDetails?.playerPosterUrl(): String =
    this?.poster.defaultUrl().orEmpty()
