package su.afk.yummy.tv.data.account.dto.passkey

import kotlinx.serialization.Serializable

/**
 * Серверные параметры для создания нового passkey (`response` из `GET /profile/passkeys/gen`).
 *
 * @property challenge Одноразовый случайный вызов сервера в Base64/Base64URL.
 * @property rp Данные проверяющей стороны (домен и название сервиса).
 * @property user Данные текущего пользователя для сохранения в аутентификаторе.
 * @property pubKeyCredParams Список поддерживаемых сервером алгоритмов подписи COSE.
 * @property excludeCredentials Список уже привязанных ключей для предотвращения дублирования на одном устройстве.
 * @property timeout Таймаут операции создания ключа в миллисекундах (`null`, если сервер не ограничил время).
 * @property extensions Дополнительные расширения WebAuthn (`null`, если не заданы сервером).
 */
@Serializable
data class YaniPasskeyGenDto(
    val challenge: String = "",
    val rp: YaniPasskeyRpDto = YaniPasskeyRpDto(),
    val user: YaniPasskeyUserDto = YaniPasskeyUserDto(),
    val pubKeyCredParams: List<YaniPasskeyPubKeyCredParamDto> = emptyList(),
    val excludeCredentials: List<YaniPasskeyExcludeCredentialDto> = emptyList(),
    val timeout: Long? = null,
    val extensions: YaniPasskeyExtensionsDto? = null,
)
