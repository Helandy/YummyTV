package su.afk.yummy.tv.domain.player.usecase

import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchResult
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import javax.inject.Inject

/** Выполняет поиск субтитров в OpenSubtitles v3 по IMDb id или названию тайтла с фильтрацией по языку. */
class SearchOpenSubtitlesUseCase @Inject constructor(
    private val repositories: Set<@JvmSuppressWildcards OpenSubtitlesRepository>,
) {
    /** Доступен ли подключённый модуль `:external:opensubtitles`. */
    val isAvailable: Boolean get() = repositories.isNotEmpty()

    suspend operator fun invoke(query: OpenSubtitlesSearchQuery): OpenSubtitlesSearchResult =
        repositories.firstOrNull()?.search(query) ?: OpenSubtitlesSearchResult(
            mediaType = query.mediaType,
            season = query.season.coerceAtLeast(1),
            episode = query.episode.coerceAtLeast(1),
        )
}
