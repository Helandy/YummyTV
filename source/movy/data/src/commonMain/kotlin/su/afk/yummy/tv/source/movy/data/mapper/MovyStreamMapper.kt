package su.afk.yummy.tv.source.movy.data.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.source.movy.data.utils.movyHeaders

private fun JsonArray?.objects(): List<JsonObject> =
    this?.mapNotNull { it as? JsonObject }.orEmpty()

private fun JsonObject.optString(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

private fun JsonObject.optJsonObject(key: String): JsonObject? =
    this[key] as? JsonObject

private fun JsonObject.optJsonArray(key: String): JsonArray? =
    this[key] as? JsonArray

private fun JsonObject.httpsUrl() = optString("url").takeIf { it.startsWith("https://") }

/** Один ответ содержит обе озвучки. Для каждого сервера собираем отдельный список качеств. */
internal fun JsonObject.toMovyStream(dub: Boolean): PlayerStreamResolveResult {
    val media = optJsonObject("mediaSources") ?: return PlayerStreamResolveResult.Unavailable()
    val kind = if (dub) "DUB" else "SUB"
    val servers = linkedMapOf<String, LinkedHashMap<String, String>>()
    media.optJsonArray("sources").objects().sortedBy {
        it.optString("quality").substringBefore("p").toIntOrNull()
    }.forEach {
        val quality = it.optString("quality")
        if (!quality.endsWith(" - $kind", ignoreCase = true)) return@forEach
        val height = quality.substringBefore("p").toIntOrNull()?.takeIf { h -> h > 0 } ?: return@forEach
        val server = it.optString("server").trim().ifBlank { return@forEach }
        val url = it.httpsUrl() ?: return@forEach
        servers.getOrPut(server) { linkedMapOf() }["${height}p"] = url
    }
    val qualities = servers["Vidstream-2"] ?: servers.values.maxByOrNull {
        it.keys.last().removeSuffix("p").toInt()
    } ?: return PlayerStreamResolveResult.Unavailable()
    val best = qualities.values.last()
    val subtitles = media.optJsonArray("subtitles").objects().mapNotNull {
        val url = it.httpsUrl() ?: return@mapNotNull null
        if (!it.optString("type").equals("vtt", true)) return@mapNotNull null
        val label = it.optString("lang").ifBlank { it.optString("language") }
        val language = when (label.substringBefore(" ").lowercase()) {
            "english" -> "en"
            "russian" -> "ru"
            "ukrainian" -> "uk"
            else -> null
        }
        AllohaSubtitleTrack(label, url, language, "vtt")
    }.distinctBy { it.url }.sortedBy { it.language != "en" }
    if (!dub && subtitles.none { it.language == "en" }) return PlayerStreamResolveResult.Unavailable()
    return PlayerStreamResolveResult.Stream(
        url = best,
        headers = movyHeaders,
        qualities = qualities,
        serverQualities = servers,
        allohaSubtitles = subtitles,
        defaultSubtitleIndex = if (dub) null else 0,
    )
}
