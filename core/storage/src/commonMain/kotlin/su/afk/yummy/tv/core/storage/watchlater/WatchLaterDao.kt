package su.afk.yummy.tv.core.storage.watchlater

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchLaterDao {

    @Query("SELECT * FROM watch_later WHERE ownerId = :ownerId ORDER BY addedAt DESC")
    fun observeAll(ownerId: Int = 0): Flow<List<WatchLaterEntry>>

    @Query("SELECT * FROM watch_later WHERE ownerId = :ownerId AND animeId = :animeId")
    fun observeByAnimeId(
        animeId: Int,
        ownerId: Int = 0,
    ): Flow<List<WatchLaterEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entry: WatchLaterEntry)

    @Query("DELETE FROM watch_later WHERE ownerId = :ownerId AND animeId = :animeId AND episode = :episode")
    suspend fun delete(
        animeId: Int,
        episode: String,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM watch_later WHERE ownerId = :ownerId AND animeId = :animeId")
    suspend fun deleteByAnimeId(
        animeId: Int,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM watch_later WHERE ownerId = :ownerId")
    suspend fun deleteByOwner(ownerId: Int)

    @Query("SELECT COUNT(*) FROM watch_later WHERE ownerId = :ownerId")
    suspend fun countByOwner(ownerId: Int = 0): Int

    @Query(
        """
        INSERT OR IGNORE INTO watch_later (
            ownerId, animeId, episode, animeTitle, posterUrl, screenshotUrl, addedAt
        )
        SELECT
            :targetOwnerId, animeId, episode, animeTitle, posterUrl, screenshotUrl, addedAt
        FROM watch_later
        WHERE ownerId = :sourceOwnerId
        """,
    )
    suspend fun copyMissingFromOwner(
        sourceOwnerId: Int = 0,
        targetOwnerId: Int,
    )
}
