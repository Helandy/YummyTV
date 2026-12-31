package su.afk.yummy.tv.core.storage.library

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM library WHERE ownerId = :ownerId ORDER BY addedAt DESC")
    fun observeAll(ownerId: Int = 0): Flow<List<LibraryEntry>>

    @Query("SELECT * FROM library WHERE ownerId = :ownerId ORDER BY addedAt DESC")
    suspend fun getAll(ownerId: Int = 0): List<LibraryEntry>

    @Query("SELECT * FROM library WHERE animeId = :animeId AND ownerId = :ownerId")
    suspend fun getByAnimeId(
        animeId: Int,
        ownerId: Int = 0,
    ): LibraryEntry?

    @Query("SELECT EXISTS(SELECT 1 FROM library WHERE animeId = :animeId AND ownerId = :ownerId AND listId >= 0)")
    fun observeIsInLibrary(
        animeId: Int,
        ownerId: Int = 0,
    ): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM library WHERE animeId = :animeId AND ownerId = :ownerId AND isFavorite = 1)")
    fun observeIsFavorite(
        animeId: Int,
        ownerId: Int = 0,
    ): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(entry: LibraryEntry)

    @Query("SELECT EXISTS(SELECT 1 FROM library_sync_states WHERE userId = :userId)")
    suspend fun hasSyncState(userId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSyncState(entry: LibrarySyncStateEntry)

    @Query("DELETE FROM library WHERE animeId = :animeId AND ownerId = :ownerId")
    suspend fun delete(
        animeId: Int,
        ownerId: Int = 0,
    )

    @Query("DELETE FROM library WHERE ownerId = :ownerId")
    suspend fun deleteByOwner(ownerId: Int)

    @Query("DELETE FROM library_sync_states WHERE userId = :userId")
    suspend fun deleteSyncState(userId: Int)
}
