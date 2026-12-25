package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Описание уже зарегистрированного ключа, который нужно исключить при повторной генерации (`GET /profile/passkeys/gen`).
 *
 * @property id Идентификатор существующего ключа в формате Base64/Base64URL.
 * @property type Тип учётных данных WebAuthn (обычно `public-key`).
 */
@Serializable
data class YaniPasskeyExcludeCredentialDto(
    val id: String = "",
    val type: String = "public-key",
)
