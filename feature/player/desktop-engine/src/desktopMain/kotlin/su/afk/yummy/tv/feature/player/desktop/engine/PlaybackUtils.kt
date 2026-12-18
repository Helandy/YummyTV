package su.afk.yummy.tv.feature.player.desktop.engine

import java.net.URI

internal fun mediaUri(value: String): String {
    val uri = URI.create(value)
    require(uri.scheme?.lowercase() in listOf("https", "http", "file"))
    require(uri.scheme == "file" || !uri.host.isNullOrBlank())
    return uri.toASCIIString()
}

// Экранируем разделители списка mpv и запрещаем внедрение дополнительных HTTP-заголовков.
internal fun headerList(headers: Map<String, String>): String =
    headers.entries.joinToString(",") { (key, value) ->
        require(key.matches(Regex("[A-Za-z0-9_-]+")))
        require(value.none { it.isISOControl() })
        "$key: " + value.replace("\\", "\\\\").replace(",", "\\,")
    }
