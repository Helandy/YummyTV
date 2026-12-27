package su.afk.yummy.tv.domain.account.model

/** Ошибка работы с developer-приложениями API Yani (`/apps`). */
class YaniDevAppException(
    message: String,
    cause: Throwable? = null,
    val httpStatus: Int? = null,
) : Exception(message, cause) {
    /**
     * Сервер отклонил операцию именно бизнес-ошибкой (например, достигнут лимит приложений),
     * а не из-за протухшей сессии (`401`), rate-limit (`429`) или сбоя сервера (`5xx`).
     */
    val isAppLimitError: Boolean
        get() = httpStatus == 400 || httpStatus == 403 || httpStatus == 422
}
