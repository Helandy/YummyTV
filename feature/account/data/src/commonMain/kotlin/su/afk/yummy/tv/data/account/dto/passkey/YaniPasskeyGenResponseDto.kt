package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Конверт ответа `GET /profile/passkeys/gen` со сгенерированными параметрами регистрации passkey.
 *
 * @property response Полезная нагрузка с параметрами WebAuthn для создания ключа.
 */
@Serializable
data class YaniPasskeyGenResponseDto(
    val response: YaniPasskeyGenDto = YaniPasskeyGenDto(),
)
