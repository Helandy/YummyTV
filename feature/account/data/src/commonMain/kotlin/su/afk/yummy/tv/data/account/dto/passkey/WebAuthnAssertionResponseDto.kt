package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Вложенный объект `response` из WebAuthn JSON ответа Android Credential Manager при входе (`AuthenticationResponseJSON`).
 *
 * @property clientDataJson Клиентские данные WebAuthn (`clientDataJSON`) в Base64URL.
 * @property authenticatorData Данные аутентификатора (`authenticatorData`) в Base64URL.
 * @property signature Криптографическая подпись challenge в Base64URL.
 * @property userHandle Идентификатор пользователя из резидентного ключа в Base64URL (`null`, если ключ не вернул `userHandle`).
 */
@Serializable
internal data class WebAuthnAssertionResponseDto(
    @SerialName("clientDataJSON") val clientDataJson: String = "",
    val authenticatorData: String = "",
    val signature: String = "",
    val userHandle: String? = null,
)
