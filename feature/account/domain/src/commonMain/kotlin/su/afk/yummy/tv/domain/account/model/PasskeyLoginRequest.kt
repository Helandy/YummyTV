package su.afk.yummy.tv.domain.account.model

/**
 * Параметры запроса входа по ключу доступа (passkey) с одноразовым серверным вызовом (challenge).
 *
 * @property challengeId Серверный идентификатор одноразового challenge из `GET /profile/passkeys/challenge`,
 *   который необходимо передать обратно при проверке подписи входа.
 * @property requestJson JSON-строка `PublicKeyCredentialRequestOptions` в формате WebAuthn
 *   (с `challenge` в Base64URL без паддинга и `rpId` проверяющей стороны) для Android Credential Manager.
 */
data class PasskeyLoginRequest(
    val challengeId: Long,
    val requestJson: String,
)
