package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Тело запроса `POST /profile/passkeys/auth` для входа по ключу доступа (passkey).
 *
 * @property id Идентификатор использованного ключа (`credentialId`) в Base64URL без паддинга.
 * @property challengeId Идентификатор ранее выданного одноразового вызова из `GET /profile/passkeys/challenge`.
 * @property response Подпись и метаданные ответа аутентификатора WebAuthn.
 * @property needJson Признак возврата сессионного токена в JSON-теле ответа вместо HTTP-cookie (`true` для мобильного клиента).
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class YaniPasskeyAuthBodyDto(
    val id: String,
    @SerialName("challenge_id") val challengeId: Long,
    val response: YaniPasskeyAuthAssertionDto,
    @EncodeDefault
    @SerialName("need_json") val needJson: Boolean = true,
)
