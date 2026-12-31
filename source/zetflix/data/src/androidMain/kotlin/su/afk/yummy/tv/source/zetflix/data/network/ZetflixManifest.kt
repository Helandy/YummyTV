package su.afk.yummy.tv.source.zetflix.data.network

import okhttp3.OkHttpClient
import okhttp3.Request
import su.afk.yummy.tv.source.zetflix.data.utils.hasPublicAddress
import su.afk.yummy.tv.source.zetflix.data.utils.isVideoManifest
import su.afk.yummy.tv.source.zetflix.data.utils.publicHttps
import java.net.URI
import java.util.concurrent.TimeUnit

// Проверяем каждый переход CDN отдельно, плееру оставляем исходный подписанный URL.
internal fun verifyManifest(
    client: OkHttpClient,
    start: URI,
    headers: Map<String, String>,
): Boolean {
    val manifestClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()
    var current = start
    repeat(5) {
        val currentHost = current.host ?: return false
        if (!hasPublicAddress(currentHost)) return false
        val request = Request.Builder()
            .url(current.toString())
            .apply { headers.forEach { (key, value) -> header(key, value) } }
            .build()
        manifestClient.newCall(request).execute().use { response ->
            when (response.code) {
                200 -> return response.body.charStream().use { reader ->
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
                    val location = response.header("Location") ?: return false
                    val nextStr = current.resolve(location).toString()
                    if (publicHttps(nextStr) == null) return false
                    current = runCatching { URI(nextStr) }.getOrNull() ?: return false
                }

                else -> return false
            }
        }
    }
    return false
}
