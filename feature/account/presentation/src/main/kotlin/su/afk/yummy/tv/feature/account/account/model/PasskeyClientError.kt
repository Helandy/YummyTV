package su.afk.yummy.tv.feature.account.account.model

/** Причины отказа системного менеджера ключей (Android Credential Manager) на устройстве. */
enum class PasskeyClientError {
    /** На устройстве или в подключённом менеджере ключей не найдено passkey для этого сервиса. */
    NO_CREDENTIALS,

    /** Сервер не подтвердил связь домена с приложением через `/.well-known/assetlinks.json` (`SecurityError`). */
    ORIGIN_NOT_VERIFIED,

    /** Ключ для этого устройства уже добавлен в аккаунт (`InvalidStateError`). */
    ALREADY_REGISTERED,

    /** Системный менеджер ключей или сервисы Google Play недоступны на устройстве. */
    UNAVAILABLE,

    /** Прочая ошибка системного менеджера учётных данных. */
    FAILED,
}
