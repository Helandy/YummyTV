package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.VideoWatchesRepository

/** Сохраняет прогресс просмотра видео без пользовательского уведомления об ошибках. */
class SaveVideoWatchProgressUseCase(
    private val repository: VideoWatchesRepository,
) {
    suspend operator fun invoke(
        videoId: Int,
        timeSeconds: Int,
        durationSeconds: Int,
        times: List<Int>,
    ): Boolean =
        repository.markWatched(videoId, timeSeconds, durationSeconds, times)
}
