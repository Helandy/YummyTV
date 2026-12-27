package su.afk.yummy.tv.core.model.settings

/** Остаток квоты запросов к `api.yani.tv` из заголовков `X-Quota-*`. */
data class YaniApiQuota(
    val limit: Long,
    val remaining: Long,
    val resetAtEpochSeconds: Long? = null,
)
