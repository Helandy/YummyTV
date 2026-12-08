package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Криптографические данные аттестации созданного ключа для `POST /profile/passkeys`.
 *
 * @property publicKey Открытый ключ в формате SubjectPublicKeyInfo (DER), закодированный в Base64URL без паддинга.
 * @property publicKeyAlgorithm Числовой идентификатор алгоритма COSE созданного ключа (например, `-7` для ES256).
 * @property attestationObject CBOR-объект аттестации аутентификатора в Base64URL без паддинга.
 * @property clientDataJson Клиентские данные WebAuthn (`clientDataJSON`) в Base64URL без паддинга.
 * @property authenticatorData Сырые данные аутентификатора (`authData`) в Base64URL без паддинга; пустая строка, если не переданы отдельно.
 */
@Serializable
data class YaniCreatePasskeyResponsePayloadDto(
    @SerialName("public_key") val publicKey: String,
    @SerialName("public_key_algorithm") val publicKeyAlgorithm: Int,
    @SerialName("attestation_object") val attestationObject: String,
    @SerialName("client_data_json") val clientDataJson: String,
    @SerialName("authenticator_data") val authenticatorData: String = "",
)
