package su.afk.yummy.tv.domain.account.model

/** Полные данные developer-приложения пользователя в API Yani (`GET /apps/{id}`). */
data class YaniDevAppDetails(
    val appId: Int,
    val name: String,
    val description: String,
    val publicToken: String,
)
