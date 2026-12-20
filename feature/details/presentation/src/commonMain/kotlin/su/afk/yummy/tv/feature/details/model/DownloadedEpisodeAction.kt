package su.afk.yummy.tv.feature.details.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import su.afk.yummy.tv.core.model.anime.AnimeVideo

/** Данные для диалога/меню действий над уже скачанной серией. */
@Immutable
data class DownloadedEpisodeAction<Id : Any>(
    val downloadId: Id,
    val episode: String,
    val downloadedDubbing: String,
    val playerName: String,
    val qualityLabel: String,
    val bytesDownloaded: Long,
    val videos: ImmutableList<AnimeVideo>,
    val hasAlternativeDubbings: Boolean,
)
