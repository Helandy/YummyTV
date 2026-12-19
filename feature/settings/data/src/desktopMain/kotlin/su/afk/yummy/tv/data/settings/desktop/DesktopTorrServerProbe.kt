package su.afk.yummy.tv.data.settings.desktop

import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.model.settings.TorrentIndexer

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository

/** Probe only the entered server, without following redirects or forwarding account credentials. */
internal class DesktopTorrServerProbe : TorrServerProbeRepository {
    override suspend fun check(address: String) = probe(TorrentSettings(torrServerUrl = address), null)

    override suspend fun probe(settings: TorrentSettings, index: TorrentIndexer?): TorrServerCheckResult = withContext(Dispatchers.IO) {
        val address = when (index) {
            null -> settings.torrServerUrl
            TorrentIndexer.JACRED -> settings.jacRedUrl
            TorrentIndexer.JACKETT -> settings.jackettUrl
        }.trim().trimEnd('/')
        val suffix = when (index) {
            null -> "/echo"
            TorrentIndexer.JACRED -> "/api/v1.0/torrents?search=naruto"
            TorrentIndexer.JACKETT -> "/api/v2.0/indexers/all/results/torznab/api?t=caps&apikey=" +
                java.net.URLEncoder.encode(settings.jackettApiKey, "UTF-8")
        }
        val code = runCatching {
            val uri = URI(address)
            require(uri.scheme in listOf("http", "https") && uri.host != null && uri.userInfo == null)
            require(uri.query == null && uri.fragment == null)
            val connection = URI(address + suffix).toURL().openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                if (index == null && settings.torrServerUser.isNotBlank()) {
                    val raw = "${settings.torrServerUser}:${settings.torrServerPassword}".toByteArray()
                    connection.setRequestProperty("Authorization", "Basic " + java.util.Base64.getEncoder().encodeToString(raw))
                }
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                val code = connection.responseCode
                if (index == TorrentIndexer.JACKETT && code in 200..299) {
                    val text = connection.inputStream.use { it.readNBytes(65536).decodeToString() }
                    if (text.contains("<caps", true)) code else 401
                } else code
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
