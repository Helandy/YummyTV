package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Подписанные аутентификатором данные проверки владения ключом для `POST /profile/passkeys/auth`.
 *
 * @property userHandle Идентификатор пользователя из резидентного ключа в Base64URL без паддинга (пустая строка, если не возвращён).
 * @property authenticatorData Сырые данные аутентификатора (`authenticatorData`) в Base64URL без паддинга.
 * @property clientDataJson Клиентские данные WebAuthn (`clientDataJSON`) в Base64URL без паддинга.
 * @property signature Криптографическая подпись вызова в Base64URL без паддинга.
 */
@Serializable
data class YaniPasskeyAuthAssertionDto(
    @SerialName("user_handle") val userHandle: String,
    @SerialName("authenticator_data") val authenticatorData: String,
    @SerialName("client_data_json") val clientDataJson: String,
    val signature: String,
)
