package su.afk.yummy.tv.domain.account.model

/** Результат автоматического получения и сохранения персонального `X-Application` токена. */
sealed interface YaniDevAppTokenResult {
    val appName: String
    val publicToken: String

    /** Создано новое приложение и применён его публичный токен. */
    data class Created(
        override val appName: String,
        override val publicToken: String,
    ) : YaniDevAppTokenResult

    /** Найдено уже существующее приложение YummyTV и применён его публичный токен. */
    data class Reused(
        override val appName: String,
        override val publicToken: String,
    ) : YaniDevAppTokenResult

    /** Создать новое приложение не удалось (например, лимит), подключён токен существующего приложения. */
    data class ReusedAfterLimit(
        override val appName: String,
        override val publicToken: String,
    ) : YaniDevAppTokenResult
}
