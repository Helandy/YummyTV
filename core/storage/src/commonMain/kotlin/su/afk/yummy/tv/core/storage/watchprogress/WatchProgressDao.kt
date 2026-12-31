package su.afk.yummy.tv.core.storage.watchprogress

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchProgressDao {

    @Query("SELECT * FROM watch_progress WHERE ownerId = :ownerId AND animeId = :animeId AND episode = :episode")
    suspend fun get(
        animeId: Int,
        episode: String,
        ownerId: Int = 0,
    ): WatchProgressEntry?

    @Query("SELECT DISTINCT ownerId FROM watch_progress ORDER BY ownerId")
    suspend fun backupOwnerIds(): List<Int>

    @Query(
        "SELECT * FROM watch_progress WHERE ownerId = :ownerId ORDER BY updatedAt DESC, animeId, episode LIMIT :limit",
    )
    suspend fun latestForBackup(
        ownerId: Int,
        limit: Int = 100,
    ): List<WatchProgressEntry>

    @Query("SELECT * FROM continue_watching_suppressions WHERE ownerId = :ownerId AND animeId IN (:animeIds)")
    suspend fun suppressionsFor(
        animeIds: List<Int>,
        ownerId: Int = 0,
    ): List<ContinueWatchingSuppressionEntry>

    @Query("SELECT * FROM watch_progress WHERE ownerId = :ownerId")
    fun observeAll(ownerId: Int = 0): Flow<List<WatchProgressEntry>>

    @Query("SELECT * FROM watch_progress WHERE ownerId = :ownerId AND animeId = :animeId")
    fun observeByAnimeId(
        animeId: Int,
        ownerId: Int = 0,
    ): Flow<List<WatchProgressEntry>>

    @Query(
        """
        SELECT * FROM watch_progress
        WHERE ownerId = :ownerId AND animeId > 0
            AND (
                (
                    durationMs > 0
                    AND positionMs >= :minPositionMs
                )
                OR (
                    durationMs = 0
                    AND positionMs = 0
                    AND episode != ''
                    AND episodeUrl != ''
                )
                OR (
                    durationMs = 0
                    AND positionMs >= :minPositionMs
                    AND (
                        videoId > 0
                        OR episode != ''
                        OR episodeUrl != ''
                    )
                )
            )
            AND NOT EXISTS (
                SELECT 1 FROM continue_watching_suppressions AS suppressed
                WHERE suppressed.ownerId = :ownerId AND suppressed.animeId = watch_progress.animeId
                    AND suppressed.suppressedAt >= watch_progress.updatedAt
            )
        ORDER BY updatedAt DESC
        """,
    )
    fun observeContinueWatching(
        minPositionMs: Long,
        ownerId: Int = 0,
    ): Flow<List<WatchProgressEntry>>

    @Query(
        """
        SELECT * FROM watch_progress
        WHERE ownerId = :ownerId AND animeId > 0
            AND (
                (
                    durationMs > 0
                    AND positionMs >= :minPositionMs
                )
                OR (
                    durationMs = 0
                    AND positionMs = 0
                    AND episode != ''
                    AND episodeUrl != ''
                )
                OR (
                    durationMs = 0
                    AND positionMs >= :minPositionMs
                    AND (
                        videoId > 0
                        OR episode != ''
                        OR episodeUrl != ''
                    )
                )
            )
            AND NOT EXISTS (
                SELECT 1 FROM continue_watching_suppressions AS suppressed
                WHERE suppressed.ownerId = :ownerId AND suppressed.animeId = watch_progress.animeId
                    AND suppressed.suppressedAt >= watch_progress.updatedAt
            )
        ORDER BY updatedAt DESC
        """,
    )
    suspend fun continueWatching(
        minPositionMs: Long,
        ownerId: Int = 0,
    ): List<WatchProgressEntry>

    @Query(
        """
        SELECT progress.* FROM watch_progress AS progress
        WHERE progress.ownerId = :ownerId AND progress.videoId > 0
            AND progress.durationMs > 0
            AND progress.positionMs >= :minPositionMs
            AND NOT EXISTS (
                SELECT 1 FROM continue_watching_suppressions AS suppressed
                WHERE suppressed.ownerId = :ownerId AND suppressed.animeId = progress.animeId
                    AND suppressed.suppressedAt >= progress.updatedAt
            )
            AND NOT EXISTS (
                SELECT 1 FROM watch_progress AS other
                WHERE other.ownerId = :ownerId AND other.videoId = progress.videoId
                    AND other.videoId > 0
                    AND other.durationMs > 0
                    AND other.positionMs >= :minPositionMs
                    AND (
                        other.updatedAt > progress.updatedAt
                        OR (
                            other.updatedAt = progress.updatedAt
                            AND (
                                other.animeId > progress.animeId
                                OR (
                                    other.animeId = progress.animeId
                                    AND other.episode > progress.episode
                                )
                            )
                        )
                    )
            )
        ORDER BY progress.updatedAt DESC
        LIMIT :limit
        """,
    )
    suspend fun latestMeaningfulVideoProgress(
        minPositionMs: Long,
        limit: Int,
        ownerId: Int = 0,
    ): List<WatchProgressEntry>

    @Query(
        """
        SELECT progress.* FROM watch_progress AS progress
        WHERE progress.ownerId = :ownerId AND progress.videoId > 0
            AND progress.durationMs > 0
            AND progress.positionMs >= :minPositionMs
            AND NOT EXISTS (
                SELECT 1 FROM watch_progress AS other
                WHERE other.ownerId = :ownerId AND other.videoId = progress.videoId
                    AND other.videoId > 0
                    AND other.durationMs > 0
                    AND other.positionMs >= :minPositionMs
                    AND (
                        other.updatedAt > progress.updatedAt
                        OR (
                            other.updatedAt = progress.updatedAt
                            AND (
                                other.animeId > progress.animeId
                                OR (
                                    other.animeId = progress.animeId
                                    AND other.episode > progress.episode
                                )
                            )
                        )
                    )
            )
        ORDER BY progress.updatedAt DESC
        """,
    )
    suspend fun allMeaningfulVideoProgress(
        minPositionMs: Long,
        ownerId: Int = 0,
    ): List<WatchProgressEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entry: WatchProgressEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSuppression(entry: ContinueWatchingSuppressionEntry)

    @Query("SELECT animeId FROM continue_watching_suppressions WHERE ownerId = :ownerId")
    suspend fun suppressedAnimeIds(ownerId: Int = 0): List<Int>

    @Query("SELECT * FROM continue_watching_suppressions WHERE ownerId = :ownerId")
    suspend fun suppressions(ownerId: Int = 0): List<ContinueWatchingSuppressionEntry>

    @Query("SELECT * FROM continue_watching_suppressions WHERE ownerId = :ownerId")
    fun observeSuppressions(ownerId: Int = 0): Flow<List<ContinueWatchingSuppressionEntry>>

    @Query(
        """
        SELECT * FROM watch_progress
        WHERE ownerId = :ownerId AND animeId > 0
            AND durationMs > 0
            AND positionMs >= :minPositionMs
        """,
    )
    suspend fun watchedProgress(
        minPositionMs: Long,
        ownerId: Int = 0,
    ): List<WatchProgressEntry>

    @Query("DELETE FROM continue_watching_suppressions WHERE ownerId = :ownerId AND animeId = :animeId")
    suspend fun deleteSuppression(
        animeId: Int,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM continue_watching_suppressions WHERE ownerId = :ownerId")
    suspend fun deleteSuppressionsByOwner(ownerId: Int)

    @Query("DELETE FROM watch_progress WHERE ownerId = :ownerId AND animeId = :animeId AND episode = :episode")
    suspend fun delete(
        animeId: Int,
        episode: String,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM watch_progress WHERE ownerId = :ownerId AND animeId = :animeId")
    suspend fun deleteByAnimeId(
        animeId: Int,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM watch_progress WHERE ownerId = :ownerId")
    suspend fun deleteByOwner(ownerId: Int)

    @Query("SELECT COUNT(*) FROM watch_progress WHERE ownerId = :ownerId")
    suspend fun countByOwner(ownerId: Int = 0): Int

    @Query(
        """
        SELECT COUNT(DISTINCT animeId) FROM watch_progress
        WHERE ownerId = :ownerId AND animeId > 0
            AND (
                (
                    durationMs > 0
                    AND positionMs >= :minPositionMs
                )
                OR (
                    durationMs = 0
                    AND positionMs = 0
                    AND episode != ''
                    AND episodeUrl != ''
                )
                OR (
                    durationMs = 0
                    AND positionMs >= :minPositionMs
                    AND (
                        videoId > 0
                        OR episode != ''
                        OR episodeUrl != ''
                    )
                )
            )
            AND NOT EXISTS (
                SELECT 1 FROM continue_watching_suppressions AS suppressed
                WHERE suppressed.ownerId = :ownerId AND suppressed.animeId = watch_progress.animeId
                    AND suppressed.suppressedAt >= watch_progress.updatedAt
            )
        """,
    )
    suspend fun countContinueWatchingAnime(
        minPositionMs: Long,
        ownerId: Int = 0,
    ): Int

    @Query(
        """
        INSERT OR IGNORE INTO continue_watching_suppressions (ownerId, animeId, suppressedAt)
        SELECT :targetOwnerId, animeId, suppressedAt
        FROM continue_watching_suppressions
        WHERE ownerId = :sourceOwnerId
            AND NOT EXISTS (
                SELECT 1 FROM watch_progress
                WHERE ownerId = :targetOwnerId AND animeId = continue_watching_suppressions.animeId
            )
        """,
    )
    suspend fun copyMissingSuppressions(
        sourceOwnerId: Int = 0,
        targetOwnerId: Int,
    )

    @Query(
        """
        INSERT OR IGNORE INTO watch_progress (
            ownerId, animeId, episode, videoId, episodeUrl, positionMs, durationMs,
            updatedAt, animeTitle, posterUrl, playerName, dubbing, screenshotUrl
        )
        SELECT
            :targetOwnerId, animeId, episode, videoId, episodeUrl, positionMs, durationMs,
            updatedAt, animeTitle, posterUrl, playerName, dubbing, screenshotUrl
        FROM watch_progress
        WHERE ownerId = :sourceOwnerId
        """,
    )
    suspend fun copyMissingProgress(
        sourceOwnerId: Int = 0,
        targetOwnerId: Int,
    )
}
