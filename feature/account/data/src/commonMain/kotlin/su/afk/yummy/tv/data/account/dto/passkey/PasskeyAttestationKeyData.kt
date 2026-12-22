package su.afk.yummy.tv.data.account.dto.passkey

/**
 * Извлечённые из CBOR `attestationObject` данные аутентификатора и открытого ключа созданного passkey.
 *
 * @property authenticatorData Сырые байты `authData`, закодированные в Base64URL без паддинга.
 * @property publicKey Открытый ключ в формате SubjectPublicKeyInfo (DER), закодированный в Base64URL без паддинга.
 * @property publicKeyAlgorithm Идентификатор алгоритма COSE (например, `-7` для ES256 или `-257` для RS256).
 */
internal data class PasskeyAttestationKeyData(
    val authenticatorData: String,
    val publicKey: String,
    val publicKeyAlgorithm: Int,
)
