package su.afk.yummy.tv.data.schedule.di

import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import su.afk.yummy.tv.data.schedule.network.YaniScheduleApi
import su.afk.yummy.tv.data.schedule.repository.CachedScheduleRepository
import su.afk.yummy.tv.domain.schedule.repository.AnimeScheduleRepository

object ScheduleDataModule {

    fun provideYaniScheduleApi(clientProvider: YaniClientProvider, fallback: YaniMirrorFallback): YaniScheduleApi =
        YaniScheduleApi(clientProvider::get, fallback)

    fun provideScheduleRepository(
        api: YaniScheduleApi,
        scheduleStore: AnimeScheduleStorage,
        settingsStore: YaniAccountSettingsStore,
    ): AnimeScheduleRepository =
        CachedScheduleRepository(api, scheduleStore, settingsStore) { seconds ->
            Instant.ofEpochSecond(seconds).atZone(ZoneId.systemDefault()).dayOfWeek
                .getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
        }
}
