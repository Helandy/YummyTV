package su.afk.yummy.tv.data.settings.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.network.probeHttpEndpoint
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository
import java.net.URI

/** Probe only the entered server, without following redirects or forwarding account credentials. */
internal class DesktopTorrServerProbe : TorrServerProbeRepository {
    override suspend fun check(address: String) = probe(TorrentSettings(torrServerUrl = address), null)

    override suspend fun probe(
        settings: TorrentSettings,
        index: TorrentIndexer?,
    ): TorrServerCheckResult = withContext(Dispatchers.IO) {
        val address = when (index) {
            null -> settings.torrServerUrl
            TorrentIndexer.JACRED -> settings.jacRedUrl
            TorrentIndexer.JACKETT -> settings.jackettUrl
        }.trim().trimEnd('/')
        val suffix = when (index) {
            null -> "/echo"
            TorrentIndexer.JACRED -> "/api/v1.0/torrents?search=naruto"
            TorrentIndexer.JACKETT ->
                "/api/v2.0/indexers/all/results/torznab/api?t=caps&apikey=" +
                    java.net.URLEncoder.encode(settings.jackettApiKey, "UTF-8")
        }
        val code = runCatching {
            val uri = URI(address)
            require(uri.scheme in listOf("http", "https") && uri.host != null && uri.userInfo == null)
            require(uri.query == null && uri.fragment == null)
            val credentials = if (index == null && settings.torrServerUser.isNotBlank()) {
                "${settings.torrServerUser}:${settings.torrServerPassword}"
            } else {
                null
            }
            val endpoint = URI(address + suffix)
            if (index == TorrentIndexer.JACKETT) {
                probeHttpEndpoint(endpoint, credentials) { it.contains("<caps", ignoreCase = true) }
            } else {
                probeHttpEndpoint(endpoint, credentials)
            }
        }.getOrDefault(0)
        when (code) {
            in 200..299 -> TorrServerCheckResult.Ok("")
            401, 403 -> TorrServerCheckResult.Unauthorized
            0 -> TorrServerCheckResult.Unreachable
            else -> TorrServerCheckResult.UnexpectedResponse(code)
        }
    }
}
