package su.afk.yummy.tv.domain.update.model

/** Список релизов недоступен. */
class ReleasesUnavailableException(cause: Throwable? = null) : Exception("GitHub releases are unavailable", cause)
