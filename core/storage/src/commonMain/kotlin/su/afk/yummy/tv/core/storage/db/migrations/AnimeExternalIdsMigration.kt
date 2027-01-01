package su.afk.yummy.tv.core.storage.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Добавляет внешние идентификаторы тайтла (Кинопоиск и Shikimori) в кэш `anime_details`. */
internal val MIGRATION_72_73 = object : Migration(72, 73) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE anime_details ADD COLUMN kinopoiskId INTEGER")
        connection.execSQL("ALTER TABLE anime_details ADD COLUMN shikimoriId INTEGER")
    }
}
