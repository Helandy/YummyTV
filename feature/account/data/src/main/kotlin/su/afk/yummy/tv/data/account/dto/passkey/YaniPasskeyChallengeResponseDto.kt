package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Конверт ответа `GET /profile/passkeys/challenge` с одноразовым вызовом для входа по passkey.
 *
 * @property response Данные challenge и его серверного идентификатора.
 */
@Serializable
data class YaniPasskeyChallengeResponseDto(
    val response: YaniPasskeyChallengeDto = YaniPasskeyChallengeDto(),
)
