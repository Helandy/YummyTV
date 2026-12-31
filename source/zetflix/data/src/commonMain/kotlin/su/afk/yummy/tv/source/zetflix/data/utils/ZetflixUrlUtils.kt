package su.afk.yummy.tv.source.zetflix.data.utils

import io.ktor.http.URLProtocol
import io.ktor.http.Url

// Принимаем только DNS-имена, исключая IP, нестандартные порты и данные авторизации.
internal fun publicHttps(value: String): Url? {
    val uri = runCatching { Url(value.trim()) }.getOrNull() ?: return null
    val host = uri.host.lowercase()
    if (host.isBlank()) return null
    if (uri.protocol != URLProtocol.HTTPS || uri.user != null || uri.password != null) return null
    if (uri.specifiedPort != 0 && uri.specifiedPort != 443) return null
    val suffix = host.substringAfterLast('.', "")
    if (suffix.length < 2 || suffix.any { it !in 'a'..'z' } ||
        suffix in setOf("local", "localhost", "internal", "lan", "home")
    ) {
        return null
    }
    return uri
}

// Вызывать только в фоновом потоке. У домена могут быть одновременно A и AAAA.
internal expect fun hasPublicAddress(host: String): Boolean

internal fun Url.hasPublicAddress(): Boolean = hasPublicAddress(host)

internal fun mirrorOrigin(
    address: String,
    catalogHost: String,
): String? {
    val host = publicHttps(address)?.host ?: return null
    return "https://$host".takeIf { host.substringAfter('.', "").equals(catalogHost, true) }
}

internal fun isVideoManifest(body: String): Boolean {
    val lines = body.lineSequence().map { it.trim() }
    return lines.firstOrNull() == "#EXTM3U" && lines.any { it.startsWith("#EXT-X-STREAM-INF:") } &&
        lines.any { it.isNotEmpty() && !it.startsWith('#') }
}
