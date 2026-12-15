package su.afk.yummy.tv.source.zetflix.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.network.di.UnauthenticatedJsonClient
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixBrowser
import su.afk.yummy.tv.source.zetflix.data.utils.hasPublicAddress
import su.afk.yummy.tv.source.zetflix.data.utils.parseZetflixPlaylist
import su.afk.yummy.tv.source.zetflix.data.utils.publicHttps
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreamsResult
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget
import su.afk.yummy.tv.source.zetflix.domain.repository.ZetflixRepository
import javax.inject.Inject

internal class ZetflixRepositoryImpl @Inject constructor(
    @param:UnauthenticatedJsonClient private val client: HttpClient,
    private val browser: ZetflixBrowser,
) : ZetflixRepository {

    override suspend fun resolveStreams(target: ZetflixTarget): ZetflixStreamsResult = try {
        val host = browser.resolveMirror(target.catalogUrl) ?: error("No Zetflix mirror")
        val url = "$host/iplayer/videodb.php?kp=${target.externalId}" +
            if (target.season > 0) "&season=${target.season}" else ""
        val html = try {
            client.get(url).bodyAsText()
        } catch (e: java.io.IOException) {
            ""
        }
        val direct = if ("new Playerjs(" in html) parse(html, target, host) else null
        val streams = direct ?: browser.load(url, target.season == 0) { parse(it, target, host) }
        streams?.let { ZetflixStreamsResult.Success(it) } ?: ZetflixStreamsResult.NotFound
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ZetflixStreamsResult.Failed("Zetflix: ${e.javaClass.simpleName}")
    }

    private suspend fun parse(body: String, target: ZetflixTarget, host: String) = withContext(Dispatchers.IO) {
        val qualities = parseZetflixPlaylist(body, target)
        qualities.entries.removeAll { publicHttps(it.value)?.hasPublicAddress() != true }
        val best = qualities.values.lastOrNull() ?: return@withContext null
        ZetflixStreams(best, mapOf("Referer" to "$host/", "Origin" to host), qualities)
    }
}
