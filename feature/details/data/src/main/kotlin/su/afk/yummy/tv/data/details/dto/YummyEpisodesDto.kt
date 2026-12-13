package su.afk.yummy.tv.data.details.dto

import kotlinx.serialization.Serializable

/**
 * Ответ YummyTV API по серии сезона: /api/anime/mal/{malId}.
 * У серий — [YummyEpisodeDto.previewUrl] (кадр серии из TMDB, w300), у серии 1 ещё [YummyEpisodeDto.stills].
 * Всё необязательное: сервер может не отдать (например, у записи, чьи серии в TMDB идут сквозной нумерацией с другой записью, если не передано смещение).
 */
@Serializable
data class YummyEpisodesDto(
    val malId: Int? = null,
    val tmdbId: Int? = null,
    val seasonNumber: Int? = null,
    /** Смещение, применённое сервером к сериям TMDB; номера в [episodes] уже сдвинуты. */
    val episodeOffset: Int? = null,
    /** IMDb id (формат `tt...`) из датасета Fribb; null, если не указан. */
    val imdbId: String? = null,
    val episodes: List<YummyEpisodeDto> = emptyList(),
)

@Serializable
data class YummyEpisodeTranslationDto(
    val title: String? = null,
    val overview: String? = null,
)

@Serializable
data class YummyEpisodeDto(
    val episodeNumber: Int = 0,
    val title: String? = null,
    val overview: String? = null,
    val previewUrl: String? = null,
    /** Своя копия кадра в AVIF на нашем хосте; файла может ещё не быть (404), тогда берётся следующий источник. */
    val previewMirrorUrl: String? = null,
    val stills: List<YummyImageDto>? = null,
    /** Переводы названий и описаний (`en`, `uk`) из объединённого JSON в статическом S3-зеркале. */
    val translations: Map<String, YummyEpisodeTranslationDto>? = null,
)
