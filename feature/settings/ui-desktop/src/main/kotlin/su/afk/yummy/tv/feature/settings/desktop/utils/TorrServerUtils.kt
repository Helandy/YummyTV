package su.afk.yummy.tv.feature.settings.desktop.utils

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Probe only the entered server, without following redirects or forwarding account credentials. */
internal suspend fun checkTorrServer(address: String): Int = withContext(Dispatchers.IO) {
    runCatching {
        val uri = URI(address)
        require(uri.scheme in listOf("http", "https") && uri.host != null && uri.userInfo == null)
        require(uri.query == null && uri.fragment == null)
        val connection = URI("$address/echo").toURL().openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.responseCode
        } finally { connection.disconnect() }
    }.getOrDefault(0)
}
