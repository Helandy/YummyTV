package su.afk.yummy.tv.domain.account.model

class LoginException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
