package su.afk.yummy.tv.source.zetflix.data.utils

import java.net.InetAddress
import java.net.URI

// Принимаем только DNS-имена, исключая IP, нестандартные порты и данные авторизации.
internal fun publicHttps(value: String): URI? {
    val uri = runCatching { URI(value) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    if (uri.scheme != "https" || uri.userInfo != null || (uri.port != -1 && uri.port != 443)) return null
    val suffix = host.substringAfterLast('.', "")
    if (suffix.length < 2 || suffix.any { it !in 'a'..'z' } || suffix in setOf("local", "localhost", "internal", "lan", "home")) return null
    return uri
}

// Вызывать только в фоновом потоке. У домена могут быть одновременно A и AAAA.
internal fun URI.hasPublicAddress(): Boolean = runCatching {
    InetAddress.getAllByName(host).all {
        !it.isAnyLocalAddress && !it.isLoopbackAddress && !it.isSiteLocalAddress &&
            !it.isLinkLocalAddress && !it.isMulticastAddress &&
            !(it.address.size == 16 && (it.address[0].toInt() and 254) == 252) &&
            !(it.address.size == 4 && it.address[0].toInt() == 100 && (it.address[1].toInt() and 192) == 64)
    }
}.getOrDefault(false)

internal fun mirrorOrigin(address: String, catalogHost: String): String? {
    val host = publicHttps(address)?.host ?: return null
    return "https://$host".takeIf { host.substringAfter('.', "").equals(catalogHost, true) }
}

internal fun isVideoManifest(body: String): Boolean {
    val lines = body.lineSequence().map { it.trim() }
    return lines.firstOrNull() == "#EXTM3U" && lines.any { it.startsWith("#EXT-X-STREAM-INF:") } &&
        lines.any { it.isNotEmpty() && !it.startsWith('#') }
}
