package su.afk.yummy.tv.domain.account.model

/**
 * Ошибка регистрации ключа доступа (passkey) на стороне сервера или при разборе ответа аутентификатора.
 *
 * @param message Описание причины отказа сервера или ошибки валидации ответа Credential Manager.
 */
class PasskeyRegistrationException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
