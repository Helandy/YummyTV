// Синхронная инициализация Room/Storage в Koin.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.core.storage.di

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.db.migrations.ALL_MIGRATIONS
import su.afk.yummy.tv.core.storage.db.migrations.MIGRATION_72_73
import su.afk.yummy.tv.core.storage.db.migrations.accountOwnershipMigration

object StorageModule {

    fun provideAppDatabase(
        context: Context,
        settings: YaniAccountSettingsStore,
        auth: YaniAuthPreferences,
    ): AppDatabase = buildDatabase(context) {
        runBlocking(Dispatchers.IO) {
            if (auth.refreshToken.first().isNotBlank()) settings.yaniUserId.first() else 0
        }
    }

    internal fun buildDatabase(
        context: Context,
        migrationOwner: () -> Int = { 0 },
    ): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "yummy_cache.db")
        .addMigrations(*ALL_MIGRATIONS, accountOwnershipMigration(migrationOwner), MIGRATION_72_73)
        .fallbackToDestructiveMigrationFrom(
            dropAllTables = true,
            1,
            2,
            3,
            4,
            5,
            6,
        )
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
        .build()
}
