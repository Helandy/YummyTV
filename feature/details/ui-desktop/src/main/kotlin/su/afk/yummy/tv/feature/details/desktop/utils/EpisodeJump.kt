package su.afk.yummy.tv.feature.details.desktop.utils

import su.afk.yummy.tv.core.common.episode.episodeGroupKey

/** Three fixed list entries precede the episode rows; missing episodes fall back to the heading. */
internal fun episodeJumpListIndex(episodes: List<String>, target: String?): Int {
    val key = target?.takeIf { it.isNotBlank() }?.episodeGroupKey() ?: return 2
    val position = episodes.indexOfFirst { it.episodeGroupKey() == key }
    return if (position >= 0) position + 3 else 2
}
