package su.afk.yummy.tv.source.movy.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.movy.data.mapper.toMovyStream
import su.afk.yummy.tv.source.movy.data.utils.movyEndpoint
import su.afk.yummy.tv.source.movy.data.utils.movyHeaders
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

internal class MovyExtraStreamRepository @Inject constructor() : ExtraStreamRepository {
    override fun supports(url: String) = url.startsWith("source://movy/")

    override suspend fun resolve(url: String): PlayerStreamResolveResult = withContext(Dispatchers.IO) {
        val endpoint = url.movyEndpoint() ?: return@withContext PlayerStreamResolveResult.Failed("Movy URL")
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 12_000
            movyHeaders.forEach(connection::setRequestProperty)
            when (val code = connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use {
                    JSONObject(it.readText()).toMovyStream(url.endsWith("/dub"))
                }

                404 -> PlayerStreamResolveResult.Unavailable()
                else -> PlayerStreamResolveResult.Failed("Movy HTTP $code")
            }
        } catch (e: IOException) {
            PlayerStreamResolveResult.Failed("Movy ${e.javaClass.simpleName}")
        } catch (_: JSONException) {
            PlayerStreamResolveResult.Failed("Movy JSON")
        } finally {
            connection.disconnect()
        }
    }
}
