package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.tv.core.network.yani.withMirrorTrace
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.isFresh
import su.afk.yummy.tv.core.utils.coroutines.di.IoApplicationScope
import su.afk.yummy.tv.data.details.dto.YaniAnimeDetailsDto
import su.afk.yummy.tv.data.details.mapper.applyLanguage
import su.afk.yummy.tv.data.details.mapper.toAnimeDetails
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.storage.mapper.toAccountUserRatingEntry
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeDetailsCache
import su.afk.yummy.tv.data.details.utils.isMinimal
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeDetails as toStoredAnimeDetails

private const val ANIME_DETAILS_TTL_MS = 24 * 60 * 60 * 1000L
private const val MIRROR_MINIMAL_DETAILS_TTL_MS = 10 * 60 * 1000L

@Singleton
internal class YaniAnimeDetailsRepository @Inject constructor(
    private val api: YaniAnimeApi,
    private val animeStorage: AnimeStorage,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
    @IoApplicationScope private val detailsScope: CoroutineScope,
) : AnimeDetailsRepository {
    private val detailsInFlight = ConcurrentHashMap<String, Deferred<AnimeDetails>>()

    override suspend fun getAnimeDetails(animeId: Int, forceRefresh: Boolean): AnimeDetails = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        val stored = animeStorage.getDetails(animeId, languageCode)
        if (!forceRefresh && stored?.isFresh(ANIME_DETAILS_TTL_MS) == true) {
            return@withContext stored.toStoredAnimeDetails()
        }

        runSuspendCatching {
            fetchDetailsShared(animeId, languageCode)
        }.getOrElse { error ->
            stored?.toStoredAnimeDetails()
                ?: throw error
        }
    }

    override suspend fun getCachedAnimeDetails(animeId: Int): AnimeDetails? = withContext(Dispatchers.IO) {
        animeStorage.getDetails(animeId, settingsStore.currentLanguageCode())
            ?.toStoredAnimeDetails()
    }

    /**
     * Детали одного тайтла на холодном кэше просят одновременно экран, видео, кадры серий и превью, и каждый шёл бы
     * в сеть отдельным запросом. Загрузка общая: пока она идёт, остальные ждут её же результат. Она живёт в своём
     * скоупе, поэтому отмена одного ожидающего не обрывает запрос для остальных.
     */
    private suspend fun fetchDetailsShared(animeId: Int, languageCode: String): AnimeDetails {
        val key = "$animeId:$languageCode"
        val deferred = detailsInFlight.getOrCreateInFlight(key) {
            detailsScope.async { fetchDetailsFromNetwork(animeId, languageCode) }
        }
        return deferred.await()
    }

    private suspend fun fetchDetailsFromNetwork(
        animeId: Int,
        languageCode: String,
    ): AnimeDetails {
        val (rawDto, fromMirror) = withMirrorTrace { api.getAnimeDetails(animeId) }
        val dto = rawDto.applyLanguage(languageCode)
        val now = System.currentTimeMillis()
        // Минимальная карточка копии считается свежей недолго: скоро снова пробуем yani или копию уже с полными деталями.
        val cache = dto.toAnimeDetailsCache(language = languageCode, cachedAt = now)
        if (fromMirror && cache != null && cache.isMinimal()) {
            // Копия беднее сохранённого: оставляем полную карточку (вызывающий отдаёт её как при сетевой ошибке).
            val stored = animeStorage.getDetails(animeId, languageCode)
            if (stored != null && !stored.isMinimal()) throw MirrorDataSkippedException()
        }
        val cachedAt = if (fromMirror && cache?.isMinimal() == true) {
            now - ANIME_DETAILS_TTL_MS + MIRROR_MINIMAL_DETAILS_TTL_MS
        } else {
            now
        }
        // Если удалось сохранить в кэш — возвращаем результат через тот же cache->domain
        // маппер, что и при чтении из кэша, чтобы свежая загрузка не расходилась с ним.
        val result = cache?.let {
            val toSave = it.copy(entry = it.entry.copy(cachedAt = cachedAt))
            animeStorage.saveDetails(toSave)
            toSave.toStoredAnimeDetails()
        } ?: dto.toAnimeDetails()
        // У копии нет поля `user`: оценка пользователя из неё затёрла бы сохранённую.
        if (!fromMirror) saveUserRatingFromDetails(dto, animeId, now)
        return result
    }

    private suspend fun saveUserRatingFromDetails(
        dto: YaniAnimeDetailsDto,
        animeId: Int,
        cachedAt: Long,
    ) {
        val userId = settingsStore.yaniUserId.first()
        if (userId <= 0 || dto.response.animeId == null) return

        accountStorage.saveUserRating(
            dto.response.user?.rating?.toInt()?.takeIf { it in 1..10 }.toAccountUserRatingEntry(
                userId = userId,
                animeId = animeId,
                cachedAt = cachedAt,
            ),
        )
    }
}
