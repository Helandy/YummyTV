package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Результат проверки входа по passkey (`response` из `POST /profile/passkeys/auth`).
 *
 * @property success Признак успешной проверки подписи и авторизации пользователя.
 * @property token Выданный сервером токен сессии Yani (заполняется при `need_json = true`).
 */
@Serializable
data class YaniPasskeyAuthResultDto(
    val success: Boolean = false,
    val token: String = "",
)
