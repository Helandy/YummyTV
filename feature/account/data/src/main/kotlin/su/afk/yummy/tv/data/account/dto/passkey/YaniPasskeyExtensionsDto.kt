package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Расширения WebAuthn при создании ключа доступа (`GET /profile/passkeys/gen`).
 *
 * @property credProps Запрашивать ли у аутентификатора свойства созданного резидентного ключа (`rk`).
 */
@Serializable
data class YaniPasskeyExtensionsDto(
    val credProps: Boolean = true,
)
