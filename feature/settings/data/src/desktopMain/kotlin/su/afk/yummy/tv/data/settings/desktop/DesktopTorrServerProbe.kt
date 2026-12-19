package su.afk.yummy.tv.data.settings.desktop

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository

/** Probe only the entered server, without following redirects or forwarding account credentials. */
internal class DesktopTorrServerProbe : TorrServerProbeRepository {
    override suspend fun check(address: String): TorrServerCheckResult = withContext(Dispatchers.IO) {
        val code = runCatching {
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
        when (code) {
            in 200..299 -> TorrServerCheckResult.Ok("")
            401, 403 -> TorrServerCheckResult.Unauthorized
            0 -> TorrServerCheckResult.Unreachable
            else -> TorrServerCheckResult.UnexpectedResponse(code)
        }
    }
}
