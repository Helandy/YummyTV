package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Допустимый криптографический алгоритм открытого ключа (`GET /profile/passkeys/gen`).
 *
 * @property type Тип учётных данных WebAuthn (по стандарту `public-key`).
 * @property alg Числовой идентификатор алгоритма COSE (например, `-7` для ES256 или `-257` для RS256).
 */
@Serializable
data class YaniPasskeyPubKeyCredParamDto(
    val type: String = "public-key",
    val alg: Int = -7,
)
