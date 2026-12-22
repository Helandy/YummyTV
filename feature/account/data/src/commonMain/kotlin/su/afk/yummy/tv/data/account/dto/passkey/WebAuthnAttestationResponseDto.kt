package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Вложенный объект `response` из WebAuthn JSON ответа Android Credential Manager при создании ключа (`RegistrationResponseJSON`).
 *
 * @property clientDataJson Клиентские данные WebAuthn (`clientDataJSON`) в Base64URL.
 * @property attestationObject CBOR-объект аттестации (`attestationObject`) в Base64URL.
 * @property authenticatorData Сырые данные аутентификатора (`authenticatorData`) в Base64URL; `null`, если провайдер не выделил поле отдельно.
 * @property publicKey Открытый ключ SubjectPublicKeyInfo (DER) в Base64URL; `null`, если провайдер включил его только внутрь `attestationObject`.
 * @property publicKeyAlgorithm Идентификатор алгоритма COSE (например, `-7`); `null`, если провайдер не заполнил поле отдельно.
 */
@Serializable
internal data class WebAuthnAttestationResponseDto(
    @SerialName("clientDataJSON") val clientDataJson: String = "",
    val attestationObject: String = "",
    val authenticatorData: String? = null,
    val publicKey: String? = null,
    val publicKeyAlgorithm: Int? = null,
)
