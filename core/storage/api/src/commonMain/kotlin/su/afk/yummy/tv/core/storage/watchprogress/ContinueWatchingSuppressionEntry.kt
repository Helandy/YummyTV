package su.afk.yummy.tv.core.storage.watchprogress

import androidx.room.Entity
import androidx.room.Index
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "continue_watching_suppressions",
    primaryKeys = ["ownerId", "animeId"],
    indices = [
        Index(value = ["suppressedAt"], name = "index_continue_watching_suppressions_suppressedAt"),
    ],
)
data class ContinueWatchingSuppressionEntry(
    val animeId: Int,
    val suppressedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val ownerId: Int = 0,
)
