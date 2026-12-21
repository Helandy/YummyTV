package su.afk.yummy.tv.core.utils.network

import java.net.URI

fun String.httpOriginOrNull(): String? =
    runCatching {
        val uri = URI(this)
        val scheme = uri.scheme ?: return@runCatching null
        val host = uri.host ?: return@runCatching null
        val port = uri.port.takeIf { it > 0 }?.let { ":$it" }.orEmpty()
        "$scheme://$host$port"
    }.getOrNull()
