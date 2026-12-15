package su.afk.yummy.tv.source.zetflix.data.network

import su.afk.yummy.tv.source.zetflix.data.utils.hasPublicAddress
import su.afk.yummy.tv.source.zetflix.data.utils.isVideoManifest
import su.afk.yummy.tv.source.zetflix.data.utils.publicHttps
import java.net.URI
import javax.net.ssl.HttpsURLConnection

// Проверяем каждый переход CDN отдельно, плееру оставляем исходный подписанный URL.
internal fun verifyManifest(start: URI, headers: Map<String, String>): Boolean {
    var current = start
    repeat(5) {
        if (!current.hasPublicAddress()) return false
        val connection = current.toURL().openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
            when (connection.responseCode) {
                200 -> return connection.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(65536)
                    var size = 0
                    while (size < buffer.size) {
                        val count = reader.read(buffer, size, buffer.size - size)
                        if (count < 0) break
                        size += count
                    }
                    isVideoManifest(String(buffer, 0, size))
                }

                301, 302, 303, 307, 308 -> {
                    val location = connection.getHeaderField("Location") ?: return false
                    current = publicHttps(current.resolve(location).toString()) ?: return false
                }

                else -> return false
            }
        } finally {
            connection.disconnect()
        }
    }
    return false
}
