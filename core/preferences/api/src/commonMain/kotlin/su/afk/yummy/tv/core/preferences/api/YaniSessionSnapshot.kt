package su.afk.yummy.tv.core.preferences.api

/** Нулевой ID означает выход, null используется для прежней записи без владельца. */
class YaniSessionSnapshot(
    val userId: Int?,
    val token: String,
)
