package su.afk.yummy.tv.source.movy.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.source.movy.data.mapper.toMovyStream
import su.afk.yummy.tv.source.movy.data.utils.movyEndpoint
import su.afk.yummy.tv.source.movy.data.utils.movyHeaders
import java.io.IOException
import javax.inject.Inject

internal class MovyExtraStreamRepository @Inject constructor(
    private val httpClient: PlayerHttpClient,
) : ExtraStreamRepository {
    override fun supports(url: String) = url.startsWith("source://movy/")

    override suspend fun resolve(url: String): PlayerStreamResolveResult = withContext(Dispatchers.IO) {
        val endpoint = url.movyEndpoint() ?: return@withContext PlayerStreamResolveResult.Failed("Movy URL")
        try {
            val response = httpClient.getText(endpoint, movyHeaders)
            when (val code = response.statusCode) {
                200 -> JSONObject(response.body).toMovyStream(url.endsWith("/dub"))
                404 -> PlayerStreamResolveResult.Unavailable()
                else -> PlayerStreamResolveResult.Failed("Movy HTTP $code")
            }
        } catch (e: IOException) {
            PlayerStreamResolveResult.Failed("Movy ${e.javaClass.simpleName}")
        } catch (_: JSONException) {
            PlayerStreamResolveResult.Failed("Movy JSON")
        }
    }
}
