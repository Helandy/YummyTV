package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * WebAuthn JSON-ответ Android Credential Manager (`CreatePublicKeyCredentialResponse.registrationResponseJson`).
 *
 * @property id Идентификатор созданного ключа (`credentialId`) в Base64URL.
 * @property rawId Дублирующий бинарный идентификатор ключа в Base64URL (используется как резерв, если `id` пуст).
 * @property authenticatorAttachment Тип размещения аутентификатора (`platform` или `cross-platform`); `null`, если провайдер не указал его.
 * @property response Поля аттестации созданного ключа.
 */
@Serializable
internal data class WebAuthnRegistrationResponseDto(
    val id: String = "",
    val rawId: String = "",
    val authenticatorAttachment: String? = null,
    val response: WebAuthnAttestationResponseDto = WebAuthnAttestationResponseDto(),
)
