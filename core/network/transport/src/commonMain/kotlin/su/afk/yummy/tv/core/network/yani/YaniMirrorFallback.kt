package su.afk.yummy.tv.core.network.yani

import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.io.IOException
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import kotlin.concurrent.Volatile

/**
 * Запасной путь для каталога, деталей и видео, когда api.yani.tv недоступен: чтение статических снимков
 * из опционального S3/CDN-зеркала (`:external:s3mirror`). Если модуль зеркала отключён или не настроен,
 * запросы идут только в yani, а его ошибки пробрасываются напрямую.
 *
 * После [FAILURES_TO_OPEN] сбоев yani подряд на [OPEN_MS] открывается «автомат»: запросы сразу идут в копию,
 * чтобы не ждать таймаут каждый раз; yani при этом пробуется заново, только если копия ответить не смогла.
 */

class YaniMirrorFallback(
    private val staticMirrorSources: Set<StaticMirrorYaniMirrorSource> = emptySet(),
    private val staticMirrorCatalogSearchSources: Set<StaticMirrorCatalogSearchSource> = emptySet(),
    private val settingsStore: YaniAccountSettingsStore,
    private val now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) {

    private val _state = MutableStateFlow(MirrorState())

    /** Идёт ли чтение из копии вместо yani и насколько свежа копия: по нему UI показывает плашку. */
    val state: StateFlow<MirrorState> = _state.asStateFlow()

    @Volatile
    private var lastCopyUpdatedSec: Long? = null

    @Volatile
    private var failures = 0

    @Volatile
    private var openUntil = 0L

    private val hasStaticMirror: Boolean
        get() = staticMirrorSources.isNotEmpty() || staticMirrorCatalogSearchSources.isNotEmpty()

    /**
     * Читает JSON копии из опционального статического S3/CDN-зеркала ([StaticMirrorYaniMirrorSource]).
     * Если зеркало не подключено или объект не найден — бросает [IOException].
     */
    suspend inline fun <reified T> mirrorGetBody(path: String): T {
        val staticMirror = staticMirrorSourceOrNull()
            ?: throw IOException("Static mirror source is not configured")
        val raw = fetchStaticMirrorText(staticMirror, path)
            ?: throw IOException("Static mirror returned no data for $path")
        return YaniApiJson.decodeFromString(raw)
    }

    @PublishedApi
    internal fun staticMirrorSourceOrNull(): StaticMirrorYaniMirrorSource? = staticMirrorSources.firstOrNull()

    @PublishedApi
    internal suspend fun fetchStaticMirrorText(
        source: StaticMirrorYaniMirrorSource,
        path: String,
    ): String? {
        val raw = source.fetchMirrorJson(path) ?: return null
        lastCopyUpdatedSec = source.lastUpdatedAtSec ?: lastCopyUpdatedSec
        return raw
    }

    /**
     * Поиск/листинг каталога `/yani/anime` по клиентскому индексу из S3/CDN-зеркала ([StaticMirrorCatalogSearchSource]).
     */
    suspend fun <T> mirrorCatalogSearch(
        query: StaticMirrorCatalogSearchQuery,
        mapHits: (List<StaticMirrorCatalogSearchHit>) -> T,
    ): T {
        val staticMirror = staticMirrorCatalogSearchSources.firstOrNull()
            ?: throw IOException("Static catalog search mirror is not configured")
        val hits = searchStaticCatalog(staticMirror, query)
            ?: throw IOException("Static catalog search mirror returned no data")
        return mapHits(hits)
    }

    private suspend fun searchStaticCatalog(
        source: StaticMirrorCatalogSearchSource,
        query: StaticMirrorCatalogSearchQuery,
    ): List<StaticMirrorCatalogSearchHit>? {
        val lang = query.language ?: currentLanguageCodeOrNull()
        val hits = source.search(if (lang != null) query.copy(language = lang) else query) ?: return null
        lastCopyUpdatedSec = source.lastUpdatedAtSec ?: lastCopyUpdatedSec
        return hits
    }

    private suspend fun currentLanguageCodeOrNull(): String? = runCatching {
        settingsStore.yaniContentLanguage.first().apiCode
    }.getOrNull()

    /** Выполняет [primary] (yani), а при его недоступности — [mirror] (статическая копия, если подключена). */
    suspend fun <T> call(
        primary: suspend () -> T,
        mirror: suspend () -> T,
    ): T {
        if (!hasStaticMirror) return primary()
        val trace = currentCoroutineContext()[MirrorTrace]
        if (now() < openUntil) {
            return callWhenOpen(primary, mirror, trace)
        }
        return try {
            runPrimary(primary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!e.isYaniOutage()) throw e
            fallbackToMirror(mirror, trace, originalError = e)
        }
    }

    private suspend fun <T> callWhenOpen(
        primary: suspend () -> T,
        mirror: suspend () -> T,
        trace: MirrorTrace?,
    ): T = try {
        mirror().also { markCopy(trace) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        runPrimary(primary)
    }

    private suspend fun <T> fallbackToMirror(
        mirror: suspend () -> T,
        trace: MirrorTrace?,
        originalError: Exception,
    ): T = try {
        mirror().also {
            recordYaniOutage()
            markCopy(trace)
        }
    } catch (m: CancellationException) {
        throw m
    } catch (_: Exception) {
        throw originalError
    }

    /** Выполняет [primary]; при успехе закрывает автомат и сбрасывает плашку копии. */
    private suspend fun <T> runPrimary(primary: suspend () -> T): T = primary().also {
        failures = 0
        openUntil = 0L
        _state.value = MirrorState()
    }

    /**
     * Учитывает сбой yani только когда копия смогла ответить — значит интернет на устройстве есть,
     * а недоступен именно yani. При полном офлайне (падают оба) автомат не открывается.
     */
    private fun recordYaniOutage() {
        if (++failures >= FAILURES_TO_OPEN) openUntil = now() + OPEN_MS
    }

    private fun markCopy(trace: MirrorTrace?) {
        trace?.fromMirror = true
        _state.value = MirrorState(active = true, copyUpdatedAtSec = lastCopyUpdatedSec)
    }

    private fun Exception.isYaniOutage() = this !is ClientRequestException

    internal companion object {
        const val FAILURES_TO_OPEN = 2
        const val OPEN_MS = 5 * 60 * 1000L
    }
}

/** [active] — ответы сейчас идут из статической копии, а не из yani; [copyUpdatedAtSec] — когда копия собрана (эпоха, секунды), если известно. */
data class MirrorState(
    val active: Boolean = false,
    val copyUpdatedAtSec: Long? = null,
)
