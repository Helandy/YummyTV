package su.afk.yummy.tv.core.storage.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.db.migrations.ALL_MIGRATIONS
import su.afk.yummy.tv.core.storage.db.migrations.accountOwnershipMigration
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        settings: YaniAccountSettingsStore,
        auth: YaniAuthPreferences,
    ): AppDatabase = buildDatabase(context) {
        runBlocking(Dispatchers.IO) {
            if (auth.refreshToken.first().isNotBlank()) settings.yaniUserId.first() else 0
        }
    }

    internal fun buildDatabase(context: Context, migrationOwner: () -> Int = { 0 }): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "yummy_cache.db")
            .addMigrations(*ALL_MIGRATIONS, accountOwnershipMigration(migrationOwner))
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
