package su.afk.yummy.tv.data.account.utils

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
private val Base64UrlNoPad = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

/**
 * Декодирует строку в формате стандартного Base64 или Base64URL (с паддингом `=` или без него).
 * Сервер Yani отдаёт `challenge` в обычном Base64, тогда как WebAuthn JSON использует Base64URL без паддинга.
 */
@OptIn(ExperimentalEncodingApi::class)
internal fun decodeBase64Flexible(value: String): ByteArray {
    val normalized = value.trim()
        .replace('+', '-')
        .replace('/', '_')
        .trimEnd('=')
    require(normalized.isNotEmpty()) { "Base64 value must not be empty" }
    return Base64UrlNoPad.decode(normalized)
}

/** Кодирует массив байт в Base64URL без символов выравнивания `=`, как требует спецификация WebAuthn JSON. */
@OptIn(ExperimentalEncodingApi::class)
internal fun encodeBase64UrlNoPad(bytes: ByteArray): String =
    Base64UrlNoPad.encode(bytes)

/** Приводит произвольную Base64/Base64URL-строку к каноническому Base64URL без паддинга. */
internal fun normalizeToBase64UrlNoPad(value: String): String =
    encodeBase64UrlNoPad(decodeBase64Flexible(value))

/** Кодирует UTF-8 строку (например, строковый `user.id` из `/profile/passkeys/gen`) в Base64URL без паддинга. */
internal fun encodeUtf8ToBase64UrlNoPad(text: String): String {
    require(text.isNotEmpty()) { "UTF-8 text for Base64URL must not be empty" }
    return encodeBase64UrlNoPad(text.encodeToByteArray())
}
