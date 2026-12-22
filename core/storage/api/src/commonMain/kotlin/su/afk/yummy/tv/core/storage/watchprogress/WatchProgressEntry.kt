package su.afk.yummy.tv.core.storage.watchprogress

import androidx.room.Entity
import androidx.room.Index
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "watch_progress",
    primaryKeys = ["ownerId", "animeId", "episode"],
    indices = [
        Index(value = ["updatedAt"], name = "index_watch_progress_updatedAt"),
    ],
)
data class WatchProgressEntry(
    val animeId: Int,
    val episode: String,
    val videoId: Int = 0,
    val episodeUrl: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val animeTitle: String = "",
    val posterUrl: String = "",
    val playerName: String = "",
    val dubbing: String = "",
    val screenshotUrl: String = "",
    val ownerId: Int = 0,
)
