package su.afk.yummy.tv.feature.details.episodes.handler



internal enum class EpisodeDownloadEnqueueResult {
    Success,
    ReplacementDeleteFailed,
    EnqueueFailed,
    MissingCandidate,
}
