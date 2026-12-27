package su.afk.yummy.tv.domain.account.model

/** Краткое описание developer-приложения пользователя в API Yani (`GET /apps`). */
data class YaniDevAppSummary(
    val appId: Int,
    val name: String,
    val description: String,
    val ownerId: Int = 0,
)
