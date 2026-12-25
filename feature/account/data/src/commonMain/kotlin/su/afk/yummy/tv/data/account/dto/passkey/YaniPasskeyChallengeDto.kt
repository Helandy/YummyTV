package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Одноразовый вызов (challenge) для входа по passkey (`response` из `GET /profile/passkeys/challenge`).
 *
 * @property challenge Случайный одноразовый вызов сервера в формате Base64 для подписи ключом доступа.
 * @property id Числовой идентификатор выданного challenge, передаваемый обратно в `challenge_id` при входе.
 * @property rpId Необязательный домен проверяющей стороны, если сервер начнёт возвращать его явно; `null`, когда поле отсутствует.
 */
@Serializable
data class YaniPasskeyChallengeDto(
    val challenge: String = "",
    val id: Long = 0L,
    @SerialName("rp_id") val rpId: String? = null,
)
