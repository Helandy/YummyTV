package su.afk.yummy.tv.domain.account.model

class RegistrationException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
