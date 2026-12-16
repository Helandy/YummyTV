package su.afk.yummy.tv.data.schedule.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.schedule.data.repository.ScheduleCacheRepository
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import kotlin.time.Duration.Companion.milliseconds
import su.afk.yummy.tv.data.schedule.network.YaniScheduleApi
import su.afk.yummy.tv.data.schedule.storage.mapper.toAnimeScheduleCache
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.domain.schedule.repository.AnimeScheduleRepository
import su.afk.yummy.tv.data.schedule.storage.mapper.toScheduleDays as toStoredScheduleDays

internal class CachedScheduleRepository(
    private val api: YaniScheduleApi,
    private val scheduleStore: AnimeScheduleStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val dayTitle: (Long) -> String,
) : AnimeScheduleRepository {

    private val schedules = ScheduleCacheRepository()

    override suspend fun getSchedule(): List<AnimeScheduleDay> = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        schedules.load(
            read = { scheduleStore.getSchedule(languageCode) },
            age = { (kotlin.time.Clock.System.now().toEpochMilliseconds() - it.cachedAt).milliseconds },
            decode = { it.toStoredScheduleDays(dayTitle) },
            store = { scheduleStore.saveSchedule(it) },
            fetch = {
                val cache = api.getSchedule().response.toAnimeScheduleCache(
                    language = languageCode,
                    cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                )
                // Расписание не бывает пустым: пустой ответ (сбой yani или пустая копия) не заменяет сохранённое.
                if (cache.items.isEmpty() && scheduleStore.getSchedule(languageCode)?.items?.isNotEmpty() == true) {
                    throw MirrorDataSkippedException()
                }
                cache
            },
        )
    }
}
