package su.afk.yummy.tv.domain.player.usecase

import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import javax.inject.Inject

/** Скачивает выбранный файл субтитров OpenSubtitles в локальный кэш и возвращает дорожку для плеера. */
class DownloadOpenSubtitlesTrackUseCase @Inject constructor(
    private val repositories: Set<@JvmSuppressWildcards OpenSubtitlesRepository>,
) {
    suspend operator fun invoke(item: OpenSubtitlesItem): ExternalSubtitleTrack {
        val repository = checkNotNull(repositories.firstOrNull()) { "OpenSubtitles module is not enabled" }
        return repository.downloadToCache(item)
    }
}
