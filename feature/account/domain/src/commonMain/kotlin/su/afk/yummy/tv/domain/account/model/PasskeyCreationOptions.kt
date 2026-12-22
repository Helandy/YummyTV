package su.afk.yummy.tv.domain.account.model

/**
 * Параметры создания нового ключа доступа (passkey) для системного менеджера учётных данных.
 *
 * @property requestJson JSON-строка `PublicKeyCredentialCreationOptions` в формате WebAuthn
 *   (бинарные поля `challenge`, `user.id` и `excludeCredentials.id` закодированы в Base64URL без паддинга)
 *   для передачи в Android Credential Manager.
 */
data class PasskeyCreationOptions(
    val requestJson: String,
)
