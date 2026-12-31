package su.afk.yummy.tv.core.network

import java.net.HttpURLConnection
import java.net.URI
import java.util.Base64

/** Изолированная проверка пользовательского сервера без редиректов и заголовков Yani. */
fun probeHttpEndpoint(
    uri: URI,
    credentials: String?,
    validateBody: ((String) -> Boolean)? = null,
): Int {
    require(uri.scheme in listOf("http", "https") && uri.host != null && uri.userInfo == null)
    val connection = uri.toURL().openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        if (credentials != null) {
            connection.setRequestProperty(
                "Authorization",
                "Basic " + Base64.getEncoder().encodeToString(credentials.toByteArray()),
            )
        }
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        val code = connection.responseCode
        if (validateBody != null && code in 200..299) {
            val text = connection.inputStream.use { it.readNBytes(65536).decodeToString() }
            if (!validateBody(text)) return 401
        }
        return code
    } finally {
        connection.disconnect()
    }
}
