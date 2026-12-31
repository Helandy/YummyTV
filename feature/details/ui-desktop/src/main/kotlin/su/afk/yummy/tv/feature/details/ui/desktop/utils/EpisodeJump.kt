package su.afk.yummy.tv.feature.details.ui.desktop.utils

import su.afk.yummy.tv.core.common.episode.episodeGroupKey

/** Resolve the episode relative to its heading after applying the configured section order. */
internal fun episodeJumpListIndex(
    episodes: List<String>,
    target: String?,
    headingIndex: Int = 2,
): Int {
    val key = target?.takeIf { it.isNotBlank() }?.episodeGroupKey() ?: return headingIndex
    val position = episodes.indexOfFirst { it.episodeGroupKey() == key }
    return if (position >= 0) headingIndex + 1 + position else headingIndex
}
