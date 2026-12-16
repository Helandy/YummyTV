package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * WebAuthn JSON-ответ Android Credential Manager при проверке ключа (`PublicKeyCredential.authenticationResponseJson`).
 *
 * @property id Идентификатор выбранного ключа (`credentialId`) в Base64URL.
 * @property rawId Дублирующий бинарный идентификатор ключа в Base64URL.
 * @property response Подписанные поля ответа аутентификатора.
 */
@Serializable
internal data class WebAuthnAuthenticationResponseDto(
    val id: String = "",
    val rawId: String = "",
    val response: WebAuthnAssertionResponseDto = WebAuthnAssertionResponseDto(),
)
