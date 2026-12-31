package su.afk.yummy.tv.feature.player.handler

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.isMeaningfulProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.model.mutation.PendingMutation
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveContinueTargetUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.SuppressContinueWatchingDisplayUseCase
import su.afk.yummy.tv.feature.player.model.PlayerProgressSnapshot
import su.afk.yummy.tv.feature.player.utils.withFullTimingIfWatched
import kotlin.concurrent.Volatile

/**
 * Плановая отправка прогресса на сервер. Частые PUT не дают радиомодулю уснуть между загрузками
 * сегментов видео и создают лишнюю нагрузку на API, поэтому плановые идут раз в 5 минут
 * (первая — после полного интервала), а уход в фон, выход, досмотр и смена видео отправляются сразу.
 */
private const val REMOTE_PROGRESS_SYNC_INTERVAL_MS = 300_000L

/** Хвост эпизода, который на сервер не отправляем как позицию/секунду (как в веб-клиенте). */
private const val WATCH_END_TOLERANCE_SECONDS = 10

/**
 * Сохраняет локальный прогресс просмотра и тихо синхронизирует его с сервером.
 *
 * Один экземпляр на ViewModel: секунды копит ViewModel, а финальную отправку при уходе делает
 * `PlayerNavigationDelegate` — без общего скоупа у него был свой пустой экземпляр и последние
 * секунды перед выходом не уходили на сервер.
 */

internal class PlayerProgressHandler(
    private val saveWatchProgress: SaveWatchProgressUseCase,
    private val saveContinueTargetUseCase: SaveContinueTargetUseCase,
    private val suppressContinueWatchingDisplayUseCase: SuppressContinueWatchingDisplayUseCase,
    private val settingsStore: SettingsStore,
    private val saveVideoWatchProgress: SaveVideoWatchProgressUseCase,
    private val pendingMutationQueue: PendingMutationQueue,
    private val nowMillis: () -> Long = { su.afk.yummy.tv.core.common.coroutines.currentEpochMillis() },
) {
    /**
     * Сериализует отправку на сервер: [saveProgress] зовут и с Main, и из app-scope (уход из плеера),
     * поэтому состояние синхронизации ниже трогается только под этим замком.
     */
    private val syncMutex = Mutex()

    @Volatile
    private var playbackOwner: Int? = null

    suspend fun bindAccount() {
        playbackOwner = settingsStore.yaniUserId.first()
    }

    private suspend fun ownerId(): Int = playbackOwner ?: settingsStore.yaniUserId.first().also {
        playbackOwner = it
    }

    private val completedRemoteVideoIds = mutableSetOf<Int>()
    private val completionAttemptedVideoIds = mutableSetOf<Int>()
    private val lastRemoteSyncAttemptAt = mutableMapOf<Int, Long>()

    /** Замок коротких секций над [watchedSecondsByVideoId]: его пишет тик плеера, читает синхронизация. */
    private val watchedLock = su.afk.yummy.tv.feature.player.utils.PlayerPresentationLock()

    /** Все уникальные просмотренные секунды-позиции по videoId (что реально проиграли). */
    private val watchedSecondsByVideoId = mutableMapOf<Int, MutableSet<Int>>()

    /**
     * Секунды, уже успешно отправленные на сервер. Сервер СУММИРУЕТ присланные `times`,
     * поэтому каждую секунду шлём ровно один раз (дельта = watched − synced).
     */
    private val syncedSecondsByVideoId = mutableMapOf<Int, MutableSet<Int>>()

    /** Позиция (сек), последней успешно отправленная по videoId: пустой повтор не шлём. */
    private val lastSentTimeSecondsByVideoId = mutableMapOf<Int, Int>()

    /** Последний снимок, ушедший в синхронизацию: при смене видео по нему досылаем его хвост. */
    private var lastRemoteSnapshot: Pair<Int, PlayerProgressSnapshot>? = null

    /** Копит реально проигранную секунду (вызывается по тику ~1с из плеера). */
    fun recordWatchedSecond(
        videoId: Int,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (videoId <= 0 || durationMs <= 0) return
        val maxSecond = ((durationMs / 1000L).toInt() - WATCH_END_TOLERANCE_SECONDS)
            .coerceAtLeast(0)
        val second = (positionMs / 1000L).toInt().coerceIn(0, maxSecond)
        watchedLock.withLock {
            watchedSecondsByVideoId.getOrPut(videoId) { mutableSetOf() }.add(second)
        }
    }

    suspend fun saveProgress(
        context: PlayerProgressContext,
        snapshot: PlayerProgressSnapshot,
        remoteVideoId: Int,
        forceRemoteSync: Boolean = false,
        leaving: Boolean = false,
    ) {
        if (snapshot.durationMs <= 0) return
        val owner = ownerId()
        withContext(AccountDataOwner(owner)) {
            val savedSnapshot = snapshot.withFullTimingIfWatched()

            if (context.animeId > 0 && savedSnapshot.episode.isNotBlank()) {
                saveWatchProgress(
                    animeId = context.animeId,
                    episode = savedSnapshot.episode,
                    videoId = savedSnapshot.videoId,
                    episodeUrl = savedSnapshot.episodeUrl,
                    positionMs = savedSnapshot.positionMs,
                    durationMs = savedSnapshot.durationMs,
                    animeTitle = context.animeTitle,
                    posterUrl = context.posterUrl,
                    playerName = savedSnapshot.playerName,
                    dubbing = savedSnapshot.dubbing,
                    screenshotUrl = savedSnapshot.screenshotUrl,
                )
            }

            AccountSessionLock.mutex.withLock {
                val stillActive = settingsStore.yaniUserId.first() == owner
                if (stillActive) flushPreviousVideoIfSwitched(remoteVideoId)
                if (owner > 0) {
                    syncRemoteProgress(
                        savedSnapshot,
                        remoteVideoId,
                        force = forceRemoteSync || leaving || !stillActive,
                        durable = leaving || !stillActive,
                    )
                }
            }
        }
    }

    /**
     * Смена серии или источника внутри плеера: секунды прошлого видео, накопленные с последней
     * плановой отправки, иначе остались бы неотправленными (плановые тики идут уже по новому id).
     */
    private suspend fun flushPreviousVideoIfSwitched(remoteVideoId: Int) {
        if (remoteVideoId <= 0) return
        val previous = watchedLock.withLock {
            lastRemoteSnapshot?.takeIf { (videoId, _) -> videoId != remoteVideoId }
        } ?: return
        val (videoId, snapshot) = previous
        syncRemoteProgress(snapshot, videoId, force = true)
    }

    suspend fun saveContinueTarget(
        context: PlayerProgressContext,
        snapshot: PlayerProgressSnapshot,
    ) = withContext(AccountDataOwner(ownerId())) {
        saveContinueTargetUseCase(
            animeId = context.animeId,
            episode = snapshot.episode,
            videoId = snapshot.videoId,
            episodeUrl = snapshot.episodeUrl,
            animeTitle = context.animeTitle,
            posterUrl = context.posterUrl,
            playerName = snapshot.playerName,
            dubbing = snapshot.dubbing,
            screenshotUrl = snapshot.screenshotUrl,
        )
    }

    suspend fun suppressContinueWatchingDisplay(context: PlayerProgressContext) =
        withContext(AccountDataOwner(ownerId())) {
            suppressContinueWatchingDisplayUseCase(context.animeId)
        }

    suspend fun shouldSuggestNextEpisodeOnWatched(): Boolean = settingsStore.suggestNextEpisodeOnWatched.first()

    /**
     * [durable] — уход с плеера или из приложения: прогресс кладём в очередь мутаций (Room + WorkManager),
     * а не шлём сами. Процесс после ухода могут заморозить или убить, а очередь дошлёт и без него.
     */
    private suspend fun syncRemoteProgress(
        snapshot: PlayerProgressSnapshot,
        videoId: Int,
        force: Boolean,
        durable: Boolean = false,
    ) {
        if (videoId <= 0) return
        watchedLock.withLock { lastRemoteSnapshot = videoId to snapshot }
        if (!isMeaningfulProgress(snapshot.positionMs, snapshot.durationMs)) {
            return
        }

        // Плановая отправка не встаёт в очередь за идущей: следующий тик пришлёт дельту. Финальная
        // (уход с экрана) дожидается, иначе накопленные секунды потерялись бы вместе с VM.
        if (force) {
            syncMutex.lock()
        } else if (!syncMutex.tryLock()) {
            return
        }
        try {
            syncRemoteProgressLocked(snapshot, videoId, force, durable)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun syncRemoteProgressLocked(
        snapshot: PlayerProgressSnapshot,
        videoId: Int,
        force: Boolean,
        durable: Boolean,
    ) {
        val watchedEnough = isWatchedProgress(
            positionMs = snapshot.positionMs,
            durationMs = snapshot.durationMs,
        )
        if (watchedEnough && videoId in completedRemoteVideoIds) return

        val now = nowMillis()
        val shouldForceCompletionSync =
            watchedEnough && videoId !in completionAttemptedVideoIds
        if (!force && !shouldForceCompletionSync && !isRemoteSyncDue(videoId, now)) return

        val durationSeconds = (snapshot.durationMs / 1000L).toInt()
        val maxSecond = (durationSeconds - WATCH_END_TOLERANCE_SECONDS).coerceAtLeast(0)
        val timeSeconds = (snapshot.positionMs / 1000L).toInt().coerceIn(0, maxSecond)
        // Дельта — фиксированная копия ДО suspend-вызова; помечаем отправленной только при успехе.
        val synced = syncedSecondsByVideoId.getOrPut(videoId) { mutableSetOf() }
        val delta = watchedLock.withLock {
            watchedSecondsByVideoId[videoId].orEmpty() - synced
        }.sorted()
        // Ни новых секунд, ни новой позиции (выход сразу после паузы, повторный финал): серверу
        // нечего сообщить. Досмотр так не отсекаем — он отмечает серию просмотренной.
        if (!shouldForceCompletionSync && delta.isEmpty() && lastSentTimeSecondsByVideoId[videoId] == timeSeconds) {
            return
        }

        lastRemoteSyncAttemptAt[videoId] = now
        if (watchedEnough) completionAttemptedVideoIds += videoId
        if (durable && enqueueDurably(videoId, timeSeconds, durationSeconds, delta, synced, watchedEnough)) return
        val result = runSuspendCatching {
            saveVideoWatchProgress(
                videoId = videoId,
                timeSeconds = timeSeconds,
                durationSeconds = durationSeconds,
                times = delta,
            )
        }
        if (result.getOrDefault(false)) {
            synced.addAll(delta)
            lastSentTimeSecondsByVideoId[videoId] = timeSeconds
            if (watchedEnough) completedRemoteVideoIds += videoId
        } else if (force || watchedEnough) {
            // Выход с экрана или досмотр без сети: позицию не теряем и досылаем, когда сеть вернётся.
            // Плановые тики в очередь не ставим — следующий пришлёт свежую позицию. Накопленные секунды
            // уходят вместе с ней, иначе сервер засчитал бы позицию, но не время просмотра.
            result.exceptionOrNull()?.let { error ->
                val queued = pendingMutationQueue.enqueueOnNetworkFailure(
                    PendingMutation.MarkWatched(
                        videoId = videoId,
                        timeSeconds = timeSeconds,
                        durationSeconds = durationSeconds,
                        times = delta,
                    ),
                    error,
                )
                // Секунды в очереди: плановые тики не должны слать их повторно и задваивать время.
                if (queued) synced.addAll(delta)
            }
        }
    }

    /** Кладёт отправку в очередь мутаций; `false` — запись не удалась, шлём как обычно. */
    private suspend fun enqueueDurably(
        videoId: Int,
        timeSeconds: Int,
        durationSeconds: Int,
        delta: List<Int>,
        synced: MutableSet<Int>,
        watchedEnough: Boolean,
    ): Boolean {
        val mutation = PendingMutation.MarkWatched(
            videoId = videoId,
            timeSeconds = timeSeconds,
            durationSeconds = durationSeconds,
            times = delta,
        )
        if (runSuspendCatching { pendingMutationQueue.enqueue(mutation) }.isFailure) return false
        // Секунды уже в очереди: плановые тики не должны слать их повторно и задваивать время.
        synced.addAll(delta)
        lastSentTimeSecondsByVideoId[videoId] = timeSeconds
        if (watchedEnough) completedRemoteVideoIds += videoId
        return true
    }

    private fun isRemoteSyncDue(
        videoId: Int,
        now: Long,
    ): Boolean {
        val lastAttempt = lastRemoteSyncAttemptAt[videoId]
        if (lastAttempt == null) {
            lastRemoteSyncAttemptAt[videoId] = now
            return false
        }
        return now - lastAttempt >= REMOTE_PROGRESS_SYNC_INTERVAL_MS
    }
}

/** Метаданные экрана, нужные для сохранения записи прогресса. */
internal data class PlayerProgressContext(
    val animeId: Int,
    val animeTitle: String,
    val posterUrl: String,
)
