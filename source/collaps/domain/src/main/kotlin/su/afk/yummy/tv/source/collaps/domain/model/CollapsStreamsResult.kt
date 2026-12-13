package su.afk.yummy.tv.source.collaps.domain.model

sealed interface CollapsStreamsResult {
    data class Success(val streams: CollapsStreams) : CollapsStreamsResult
    data object NotFound : CollapsStreamsResult
    data class Failed(val reason: String) : CollapsStreamsResult
}
