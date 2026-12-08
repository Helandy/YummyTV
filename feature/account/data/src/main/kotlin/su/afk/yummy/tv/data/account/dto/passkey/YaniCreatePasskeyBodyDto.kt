package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Тело запроса `POST /profile/passkeys` для сохранения нового ключа доступа пользователя.
 *
 * @property id Идентификатор созданного ключа (`credentialId`) в Base64URL без паддинга.
 * @property type Тип привязки аутентификатора: `platform` (встроенный на устройстве) или `cross-platform` (внешний ключ).
 * @property response Поля аттестации и открытого ключа из ответа аутентификатора.
 */
@Serializable
data class YaniCreatePasskeyBodyDto(
    val id: String,
    val type: String,
    val response: YaniCreatePasskeyResponsePayloadDto,
)
