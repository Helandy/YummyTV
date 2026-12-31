package su.afk.yummy.tv.di.feature.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository
import kotlin.io.encoding.Base64

private class IosTorrServerProbe(private val httpClient: HttpClient) : TorrServerProbeRepository {

    override suspend fun check(address: String): TorrServerCheckResult =
        probe(TorrentSettings(torrServerUrl = address), index = null)

    override suspend fun probe(
        settings: TorrentSettings,
        index: TorrentIndexer?,
    ): TorrServerCheckResult = withContext(Dispatchers.IO) {
        val rawAddress = when (index) {
            null -> settings.torrServerUrl
            TorrentIndexer.JACRED -> settings.jacRedUrl
            TorrentIndexer.JACKETT -> settings.jackettUrl
        }.trim().trimEnd('/')
        if (rawAddress.isEmpty()) return@withContext TorrServerCheckResult.Unreachable
        val address = if (rawAddress.contains("://")) rawAddress else "http://$rawAddress"
        val parsed = runCatching { Url(address) }.getOrNull()
            ?: return@withContext TorrServerCheckResult.Unreachable
        if (parsed.protocol.name !in setOf("http", "https") || parsed.host.isBlank()) {
            return@withContext TorrServerCheckResult.Unreachable
        }
        val suffix = when (index) {
            null -> "/echo"
            TorrentIndexer.JACRED -> "/api/v1.0/torrents?search=naruto"
            TorrentIndexer.JACKETT ->
                "/api/v2.0/indexers/all/results/torznab/api?t=caps&apikey=" +
                    settings.jackettApiKey.encodeURLParameter()
        }
        val response = runCatching {
            httpClient.get(address + suffix) {
                expectSuccess = false
                timeout {
                    connectTimeoutMillis = 5_000
                    requestTimeoutMillis = 8_000
                }
                if (index == null && settings.torrServerUser.isNotBlank()) {
                    val token = Base64.Default.encode(
                        "${settings.torrServerUser}:${settings.torrServerPassword}".encodeToByteArray(),
                    )
                    header("Authorization", "Basic $token")
                }
            }
        }.getOrNull() ?: return@withContext TorrServerCheckResult.Unreachable

        val code = response.status.value
        when (code) {
            in 200..299 -> {
                if (index == TorrentIndexer.JACKETT) {
                    val body = runCatching { response.bodyAsText() }.getOrDefault("")
                    if (!body.contains("<caps", ignoreCase = true)) {
                        return@withContext TorrServerCheckResult.UnexpectedResponse(code)
                    }
                }
                TorrServerCheckResult.Ok("")
            }

            401, 403 -> TorrServerCheckResult.Unauthorized
            else -> TorrServerCheckResult.UnexpectedResponse(code)
        }
    }
}

val iosSettingsDataModule = module {
    includes(featureSettingsDataModule)
    single<TorrServerProbeRepository> { IosTorrServerProbe(httpClient = get(named("UnauthenticatedJsonClient"))) }
}
