package su.afk.yummy.tv.domain.player.usecase

import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository

/** Скачивает выбранный файл субтитров OpenSubtitles в локальный кэш и возвращает дорожку для плеера. */
class DownloadOpenSubtitlesTrackUseCase(
    private val repositories: Set<OpenSubtitlesRepository>,
) {
    suspend operator fun invoke(item: OpenSubtitlesItem): ExternalSubtitleTrack {
        val repository = checkNotNull(repositories.firstOrNull()) { "OpenSubtitles module is not enabled" }
        return repository.downloadToCache(item)
    }
}
