package su.afk.yummy.tv.core.storage.watchprogress

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import su.afk.yummy.tv.core.preferences.auth.readBackupMigrationOwnerId
import su.afk.yummy.tv.core.preferences.auth.readBackupProjectedUserId
import su.afk.yummy.tv.core.storage.di.StorageModule
import java.io.File

class WatchProgressBackupAgent : BackupAgent() {
    private val snapshotFile get() = File(filesDir, "watch-progress-backup.json")

    /** Готовит снимок перед обычным файловым бэкапом Android. */
    override fun onFullBackup(data: FullBackupDataOutput) {
        val file = snapshotFile
        try {
            val payload = withHistory(WatchProgressBackupSnapshot::build)
            file.writeText(payload)
            super.onFullBackup(data)
        } finally {
            file.delete()
        }
    }

    /** Объединяет восстановленную историю с локальной в одной транзакции. */
    override fun onRestoreFinished() {
        super.onRestoreFinished()
        val file = snapshotFile
        if (!file.isFile) return
        try {
            val payload = file.readText()
            withHistory { dao ->
                WatchProgressBackupSnapshot.restore(
                    payload = payload,
                    dao = dao,
                    legacyOwnerId = { readBackupProjectedUserId(this@WatchProgressBackupAgent) },
                )
            }
        } catch (error: SerializationException) {
            Log.w(TAG, "Invalid watch progress snapshot", error)
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Invalid watch progress snapshot", error)
        } finally {
            file.delete()
        }
    }

    /** В режиме системного восстановления Android может запустить агент без Hilt Application. */
    private fun <T> withHistory(block: suspend (WatchProgressDao) -> T): T = runBlocking(Dispatchers.IO) {
        val db = StorageModule.buildDatabase(this@WatchProgressBackupAgent) {
            runBlocking(Dispatchers.IO) { readBackupMigrationOwnerId(this@WatchProgressBackupAgent) }
        }
        try {
            db.withTransaction { block(db.watchProgressDao()) }
        } finally {
            db.close()
        }
    }

    // При fullBackupOnly Android использует файловые колбэки агента.
    override fun onBackup(oldState: ParcelFileDescriptor?, data: BackupDataOutput, newState: ParcelFileDescriptor) = Unit

    override fun onRestore(data: BackupDataInput, appVersionCode: Int, newState: ParcelFileDescriptor) = Unit

    private companion object {
        const val TAG = "WatchProgressBackup"
    }
}
