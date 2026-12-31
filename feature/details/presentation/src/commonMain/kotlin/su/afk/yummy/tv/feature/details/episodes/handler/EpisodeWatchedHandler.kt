package su.afk.yummy.tv.feature.details.episodes.handler

import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.model.mutation.PendingMutation
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.domain.account.model.VideoWatchSyncItem
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SyncVideoWatchesUseCase
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus
import su.afk.yummy.tv.feature.details.episodes.utils.watchStatus
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex

/**
 * Отметка серии просмотренной без фактического воспроизведения — и снятие такой отметки.
 *
 * Локальное состояние пишется всегда, серверное — только под авторизованным аккаунтом. Отдельного
 * флага "просмотрено" нет ни локально, ни на сервере: локально это позиция, равная длительности,
 * на сервере — `PUT /video` с временем у конца серии.
 */
internal class EpisodeWatchedHandler(
    private val markEpisodeWatchedLocally: suspend (Int, String, AnimeVideo, Long, EpisodeMeta) -> Unit,
    private val clearEpisodeWatchProgress: suspend (Int, String) -> Unit,
    private val saveVideoWatchProgress: SaveVideoWatchProgressUseCase,
    private val syncVideoWatches: SyncVideoWatchesUseCase,
    private val removeWatchedVideos: RemoveWatchedVideosUseCase,
    private val pendingMutationQueue: PendingMutationQueue,
    private val nowSeconds: () -> Int = { (currentEpochMillis() / 1_000L).toInt().coerceAtLeast(1) },
) {

    /**
     * Возвращает false, если серверная часть не удалась. Локальная отметка при этом уже проставлена:
     * расхождение подчистится ближайшим перезапросом списка серий.
     */
    suspend fun markWatched(
        animeId: Int,
        episode: String,
        videos: List<AnimeVideo>,
        bestDubbing: String,
        existing: AnimeWatchProgress?,
        meta: EpisodeMeta,
        isSignedIn: Boolean,
    ): Boolean {
        val target = videos.representativeVideo(bestDubbing, existing) ?: return true
        val durationMs = resolveDurationMs(existing, videos)

        markEpisodeWatchedLocally(animeId, episode, target, durationMs, meta)

        if (!isSignedIn || target.id <= 0) return true
        val durationSeconds = (durationMs / 1_000L).toInt()
        val timeSeconds = (durationSeconds - WATCH_END_TOLERANCE_SECONDS).coerceAtLeast(0)
        return runCatchingMutation(
            PendingMutation.MarkWatched(target.id, timeSeconds, durationSeconds),
        ) {
            saveVideoWatchProgress(
                videoId = target.id,
                timeSeconds = timeSeconds,
                durationSeconds = durationSeconds,
                // Серия не просматривалась фактически, поэтому просмотренных секунд не добавляем:
                // сервер считает spent_time именно из times.
                times = emptyList(),
            )
        }
    }

    /**
     * Снимает отметку. На сервере чистятся отметки всех озвучек серии — иначе оставшаяся отметка
     * другой озвучки вернёт статус при слиянии локального и серверного прогресса.
     */
    suspend fun unmarkWatched(
        animeId: Int,
        episode: String,
        videos: List<AnimeVideo>,
        isSignedIn: Boolean,
    ): Boolean {
        clearEpisodeWatchProgress(animeId, episode)

        if (!isSignedIn) return true
        val videoIds = videos.map { it.id }.filter { it > 0 }
        return videoIds.isEmpty() || runCatchingMutation(PendingMutation.RemoveWatched(videoIds)) {
            removeWatchedVideos(videoIds)
        }
    }

    /**
     * Сетевые сбои ставятся в offline-очередь и считаются успехом — локальная отметка уже
     * применена, а [PendingMutationQueue] дошлёт мутацию, как только появится сеть.
     * Остальные ошибки (не связанные с сетью) по-прежнему возвращают false.
     */
    private suspend fun runCatchingMutation(
        mutation: PendingMutation,
        block: suspend () -> Boolean,
    ): Boolean = runSuspendCatching {
        block()
    }.getOrElse { error ->
        pendingMutationQueue.enqueueOnNetworkFailure(mutation, error)
    }

    /**
     * Длительность нужна обязательно: правило "просмотрено" не работает при нулевой длительности.
     * Берём известную из уже сохранённого прогресса, затем из данных серии, и лишь в крайнем
     * случае — типовую длительность эпизода.
     */
    private fun resolveDurationMs(
        existing: AnimeWatchProgress?,
        videos: List<AnimeVideo>,
    ): Long = existing?.durationMs?.takeIf { it > 0L }
        ?: videos.firstNotNullOfOrNull { video ->
            video.durationSeconds?.takeIf { it > 0 }?.times(1_000L)
        }
        ?: FALLBACK_EPISODE_DURATION_MS

    /**
     * Видео, к которому привязывается отметка: сначала то, по которому прогресс уже есть, затем
     * озвучка по умолчанию для тайтла, иначе первое доступное.
     */
    private fun List<AnimeVideo>.representativeVideo(
        bestDubbing: String,
        existing: AnimeWatchProgress?,
    ): AnimeVideo? = firstOrNull { existing != null && existing.videoId > 0 && it.id == existing.videoId }
        ?: firstOrNull { bestDubbing.isNotBlank() && it.dubbing == bestDubbing }
        ?: firstOrNull()

    private companion object {
        /** Тот же допуск до конца серии, что использует прогресс плеера. */
        const val WATCH_END_TOLERANCE_SECONDS = 10

        /** 24 минуты — типовая длительность серии, когда API её не сообщил. */
        const val FALLBACK_EPISODE_DURATION_MS = 24 * 60 * 1_000L

        /** Размер пачки для массовой отметки через `POST /video`. */
        const val BULK_SYNC_CHUNK_SIZE = 50
    }

    private data class BulkMarkItem(
        val videoId: Int,
        val timeSeconds: Int,
        val durationSeconds: Int,
    )

    /**
     * Массовая отметка или снятие отметки для всех серий до [targetEpisode] включительно.
     * Для >1 серии шлёт пакетный `POST /video` (вместо N `PUT /video/{id}`) и один `DELETE /video`.
     */
    suspend fun setWatchedThrough(
        animeId: Int,
        groups: List<EpisodesState.EpisodeGroup>,
        targetEpisode: String,
        progressProvider: () -> DetailsWatchProgressIndex,
        watched: Boolean,
        bestDubbing: String,
        meta: EpisodeMeta,
        isSignedIn: Boolean,
        fallback: EpisodesState.EpisodeGroup? = null,
    ): Boolean {
        val index = groups.indexOfFirst { it.episode == targetEpisode.episodeGroupKey() }
        val targets = if (index < 0) {
            listOfNotNull(fallback)
        } else {
            groups.take(index + 1)
        }
        val progress = progressProvider()
        val toChange = targets.filter { group ->
            val isWatched = progress.bestFor(group.videos)?.isWatchedProgress() == true
            val hasProgress = group.videos.watchStatus(progress) != EpisodeWatchStatus.None
            if (watched) !isWatched else (isWatched || hasProgress)
        }
        if (toChange.isEmpty()) return true

        return if (watched) {
            markGroupsWatched(
                animeId = animeId,
                toChange = toChange,
                progress = progress,
                context = BulkMarkContext(bestDubbing = bestDubbing, meta = meta, isSignedIn = isSignedIn),
            )
        } else {
            unmarkGroupsWatched(animeId, toChange, isSignedIn)
        }
    }

    private data class BulkMarkContext(
        val bestDubbing: String,
        val meta: EpisodeMeta,
        val isSignedIn: Boolean,
    )

    private suspend fun markGroupsWatched(
        animeId: Int,
        toChange: List<EpisodesState.EpisodeGroup>,
        progress: DetailsWatchProgressIndex,
        context: BulkMarkContext,
    ): Boolean {
        if (toChange.size == 1) {
            val group = toChange.first()
            val episode = group.videos.firstOrNull()?.episode ?: return true
            return markWatched(
                animeId = animeId,
                episode = episode,
                videos = group.videos,
                bestDubbing = context.bestDubbing,
                existing = progress.bestFor(group.videos),
                meta = context.meta,
                isSignedIn = context.isSignedIn,
            )
        }
        val bulkItems = mutableListOf<BulkMarkItem>()
        for (group in toChange) {
            val episode = group.videos.firstOrNull()?.episode
            val existing = progress.bestFor(group.videos)
            val target = if (episode != null) group.videos.representativeVideo(context.bestDubbing, existing) else null
            if (episode != null && target != null) {
                val durationMs = resolveDurationMs(existing, group.videos)
                markEpisodeWatchedLocally(animeId, episode, target, durationMs, context.meta)
                if (context.isSignedIn && target.id > 0) {
                    val durationSeconds = (durationMs / 1_000L).toInt()
                    val timeSeconds = (durationSeconds - WATCH_END_TOLERANCE_SECONDS).coerceAtLeast(1)
                    bulkItems += BulkMarkItem(target.id, timeSeconds, durationSeconds)
                }
            }
        }
        if (!context.isSignedIn || bulkItems.isEmpty()) return true
        return syncBulkWatchedChunks(bulkItems)
    }

    private suspend fun syncBulkWatchedChunks(bulkItems: List<BulkMarkItem>): Boolean {
        val dateSeconds = nowSeconds()
        var succeeded = true
        for (chunk in bulkItems.chunked(BULK_SYNC_CHUNK_SIZE)) {
            val chunkSucceeded = runSuspendCatching {
                syncVideoWatches(
                    chunk.map { item ->
                        VideoWatchSyncItem(
                            videoId = item.videoId,
                            timeSeconds = item.timeSeconds,
                            dateSeconds = dateSeconds,
                        )
                    },
                )
            }.getOrElse { error ->
                chunk.all { item ->
                    pendingMutationQueue.enqueueOnNetworkFailure(
                        PendingMutation.MarkWatched(item.videoId, item.timeSeconds, item.durationSeconds),
                        error,
                    )
                }
            }
            succeeded = chunkSucceeded && succeeded
        }
        return succeeded
    }

    private suspend fun unmarkGroupsWatched(
        animeId: Int,
        toChange: List<EpisodesState.EpisodeGroup>,
        isSignedIn: Boolean,
    ): Boolean {
        val videoIds = linkedSetOf<Int>()
        for (group in toChange) {
            val episode = group.videos.firstOrNull()?.episode ?: continue
            clearEpisodeWatchProgress(animeId, episode)
            group.videos.forEach { video -> if (video.id > 0) videoIds += video.id }
        }
        if (!isSignedIn || videoIds.isEmpty()) return true
        val ids = videoIds.toList()
        return runCatchingMutation(PendingMutation.RemoveWatched(ids)) {
            removeWatchedVideos(ids)
        }
    }
}
