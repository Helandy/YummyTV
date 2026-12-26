package su.afk.yummy.tv.source.zetflix.domain.model

sealed interface ZetflixStreamsResult {
    data class Success(val streams: ZetflixStreams) : ZetflixStreamsResult
    data object NotFound : ZetflixStreamsResult
    data class Failed(val reason: String) : ZetflixStreamsResult
}
