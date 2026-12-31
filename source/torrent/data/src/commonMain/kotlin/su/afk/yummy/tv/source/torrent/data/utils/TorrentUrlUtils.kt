package su.afk.yummy.tv.source.torrent.data.utils

import io.ktor.http.encodeURLParameter
import kotlin.io.encoding.Base64

/** Адрес сервера в виде `scheme://host[:port]` без хвостового `/`; без схемы считаем `http://` (LAN). */
internal fun normalizeBaseUrl(raw: String): String {
    val trimmed = raw.trim().trimEnd('/')
    if (trimmed.isEmpty()) return trimmed
    return if (trimmed.contains("://")) trimmed else "http://$trimmed"
}

/** Basic-авторизация TorrServer; без логина заголовков нет. */
internal fun basicAuthHeaders(
    user: String,
    password: String,
): Map<String, String> {
    if (user.isBlank()) return emptyMap()
    val token = Base64.Default.encode("$user:$password".encodeToByteArray())
    return mapOf("Authorization" to "Basic $token")
}

/** Кодирует сегмент пути/значение запроса: пробел как `%20`, а не `+`. */
internal fun String.urlEncoded(): String = encodeURLParameter(spaceToPlus = false)
