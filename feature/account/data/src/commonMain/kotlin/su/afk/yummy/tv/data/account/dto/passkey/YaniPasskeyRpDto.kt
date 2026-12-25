package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Описание проверяющей стороны (Relying Party) в параметрах генерации passkey (`GET /profile/passkeys/gen`).
 *
 * @property id Домен проверяющей стороны (например, `api.yani.tv`), к которому привязывается создаваемый ключ.
 * @property name Отображаемое название сервиса для системного диалога создания ключа.
 */
@Serializable
data class YaniPasskeyRpDto(
    val id: String = "",
    val name: String = "",
)
