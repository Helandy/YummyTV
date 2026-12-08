package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Данные пользователя для привязки создаваемого passkey (`GET /profile/passkeys/gen`).
 *
 * @property id Строковый идентификатор пользователя на стороне Yani (перед передачей в WebAuthn
 *   кодируется в UTF-8 байты и затем в Base64URL).
 * @property name Логин/никнейм аккаунта для идентификации записи в менеджере ключей.
 * @property displayName Отображаемое имя пользователя в системном окне Credential Manager.
 */
@Serializable
data class YaniPasskeyUserDto(
    val id: String = "",
    val name: String = "",
    val displayName: String = "",
)
