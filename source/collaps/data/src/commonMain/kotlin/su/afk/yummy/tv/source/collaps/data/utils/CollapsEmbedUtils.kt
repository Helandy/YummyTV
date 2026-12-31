package su.afk.yummy.tv.source.collaps.data.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import su.afk.yummy.tv.source.collaps.domain.model.CollapsSubtitle

internal data class CollapsParsedEpisode(
    val season: Int,
    val episode: String,
    val hls: String?,
    val dash: String?,
    val dasha: String?,
    val audioNames: List<String>,
    val subtitles: List<CollapsSubtitle>,
)

internal object CollapsEmbedUtils {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val hlsRegex = Regex("""hls\s*:\s*"(https?://[^"]+\.m3u[^"]*)"""")
    private val dashRegex = Regex("""\bdash\s*:\s*"(https?://[^"]+\.mp[^"]*)"""")
    private val dashaRegex = Regex("""\bdasha\s*:\s*"(https?://[^"]+\.mp[^"]*)"""")
    private val audioNamesRegex = Regex("""audio\s*:\s*\{\s*"names"\s*:\s*(\[[^\]]*\])""")
    private val ccRegex = Regex("""\bcc\s*:\s*(\[[^\n]*?\])""")

    /** Разбирает HTML-страницу `api.luxembd.ws/embed/...` в плоский список серий (или 1 запись `season=0` для фильма). */
    fun parseEpisodes(html: String): List<CollapsParsedEpisode> {
        val mkIdx = html.indexOf("makePlayer({")
        if (mkIdx < 0) return emptyList()
        val body = html.substring(mkIdx)
        val seasonsIdx = body.indexOf("seasons:")
        return if (seasonsIdx >= 0) {
            parseSeries(body, seasonsIdx)
        } else {
            parseMovie(body)?.let(::listOf).orEmpty()
        }
    }

    /** Подбирает индекс аудиодорожки по имени озвучки; при отсутствии совпадения возвращает 0. */
    fun resolveAudioIndex(
        audioNames: List<String>,
        requestedDubbing: String,
    ): Int {
        if (audioNames.isEmpty()) return 0
        val target = requestedDubbing.trim()
        val exact = audioNames.indexOfFirst { it.equals(target, ignoreCase = true) }
        if (exact >= 0) return exact
        val normalizedTarget = normalizeName(target)
        val fuzzy = audioNames.indexOfFirst { normalizeName(it) == normalizedTarget }
        return if (fuzzy >= 0) fuzzy else 0
    }

    private fun parseSeries(
        body: String,
        seasonsIdx: Int,
    ): List<CollapsParsedEpisode> {
        val rawArray = extractJsonArray(body, seasonsIdx + "seasons:".length) ?: return emptyList()
        val array = runCatching { json.parseToJsonElement(rawArray).jsonArray }.getOrNull() ?: return emptyList()
        return array.flatMap { seasonEl ->
            val seasonObj = seasonEl as? JsonObject ?: return@flatMap emptyList()
            if (seasonObj["blocked"]?.jsonPrimitive?.booleanOrNull == true) return@flatMap emptyList()
            val seasonNum = seasonObj["season"]?.jsonPrimitive?.intOrNull ?: return@flatMap emptyList()
            val episodesArr = seasonObj["episodes"] as? JsonArray ?: return@flatMap emptyList()
            episodesArr.mapNotNull { epEl -> parseSeasonEpisode(seasonNum, epEl as? JsonObject) }
        }
    }

    private fun parseSeasonEpisode(
        seasonNum: Int,
        epObj: JsonObject?,
    ): CollapsParsedEpisode? {
        if (epObj == null) return null
        val epLabel = epObj["episode"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val hls = epObj["hls"]?.jsonPrimitive?.contentOrNull?.cleanStreamUrl()
        val dash = epObj["dash"]?.jsonPrimitive?.contentOrNull?.cleanStreamUrl()
        val dasha = epObj["dasha"]?.jsonPrimitive?.contentOrNull?.cleanStreamUrl()
        if (hls == null && dash == null && dasha == null) return null

        val audioNames = (epObj["audio"] as? JsonObject)
            ?.get("names")
            ?.let { it as? JsonArray }
            ?.let(::parseAudioNames)
            .orEmpty()
        val subtitles = (epObj["cc"] as? JsonArray)?.let(::parseSubtitles).orEmpty()
        return CollapsParsedEpisode(
            season = seasonNum,
            episode = epLabel,
            hls = hls,
            dash = dash,
            dasha = dasha,
            audioNames = audioNames,
            subtitles = subtitles,
        )
    }

    private fun parseMovie(body: String): CollapsParsedEpisode? {
        if (Regex("""blocked\s*:\s*true\b""").containsMatchIn(body.take(300))) return null
        val hls = hlsRegex.find(body)?.groupValues?.get(1)?.cleanStreamUrl()
        val dash = dashRegex.find(body)?.groupValues?.get(1)?.cleanStreamUrl()
        val dasha = dashaRegex.find(body)?.groupValues?.get(1)?.cleanStreamUrl()
        if (hls == null && dash == null && dasha == null) return null

        val audioNames = audioNamesRegex.find(body)?.groupValues?.get(1)?.let { raw ->
            runCatching { json.parseToJsonElement(raw).jsonArray }.getOrNull()?.let(::parseAudioNames)
        }.orEmpty()
        val subtitles = ccRegex.find(body)?.groupValues?.get(1)?.let { raw ->
            runCatching { json.parseToJsonElement(raw).jsonArray }.getOrNull()?.let(::parseSubtitles)
        }.orEmpty()

        return CollapsParsedEpisode(
            season = 0,
            episode = "1",
            hls = hls,
            dash = dash,
            dasha = dasha,
            audioNames = audioNames,
            subtitles = subtitles,
        )
    }

    private fun parseAudioNames(array: JsonArray): List<String> = array.map { el ->
        el.jsonPrimitive.contentOrNull.orEmpty().trim()
    }

    private fun parseSubtitles(array: JsonArray): List<CollapsSubtitle> = array.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val url = obj["url"]?.jsonPrimitive?.contentOrNull?.cleanStreamUrl() ?: return@mapNotNull null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: "Subtitles"
        CollapsSubtitle(name = name, url = url, language = inferLanguage(name))
    }

    private fun inferLanguage(label: String): String? {
        val lower = label.lowercase()
        return when {
            "рус" in lower || "rus" in lower -> "ru"
            "укр" in lower || "ukr" in lower -> "uk"
            "eng" in lower || "англ" in lower -> "en"
            "jap" in lower || "яп" in lower -> "ja"
            else -> null
        }
    }

    private fun String.cleanStreamUrl(): String? = replace("\\u0026", "&").replace("\\/", "/").trim().takeIf {
        it.startsWith("http")
    }

    private fun normalizeName(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }

    private fun extractJsonArray(
        text: String,
        startIdx: Int,
    ): String? {
        val open = text.indexOf('[', startIdx)
        if (open < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in open until text.length) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) return text.substring(open, i + 1)
                    }
                }
            }
        }
        return null
    }
}
