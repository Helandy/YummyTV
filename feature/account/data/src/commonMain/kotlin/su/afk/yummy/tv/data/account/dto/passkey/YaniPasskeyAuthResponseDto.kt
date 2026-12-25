package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Конверт ответа `POST /profile/passkeys/auth` при авторизации по ключу доступа.
 *
 * @property response Статус авторизации и сессионный токен пользователя.
 */
@Serializable
data class YaniPasskeyAuthResponseDto(
    val response: YaniPasskeyAuthResultDto = YaniPasskeyAuthResultDto(),
)
