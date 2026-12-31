package su.afk.yummy.tv.feature.player.extractor.common

import org.json.JSONObject
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import java.net.URL
import java.nio.charset.Charset

actual fun ByteArray.decodeCharset(charsetName: String): String = toString(Charset.forName(charsetName))

internal actual fun resolveRelativeUrlPlatform(
    raw: String,
    baseUrl: String,
): String? = runCatching { URL(URL(baseUrl), raw).toString() }.getOrNull()

suspend fun PlayerHttpClient.fetchJson(
    url: String,
    headers: Map<String, String>,
    throwOnFailure: Boolean = false,
): JSONObject = JSONObject(fetchText(url = url, headers = headers, throwOnFailure = throwOnFailure))
