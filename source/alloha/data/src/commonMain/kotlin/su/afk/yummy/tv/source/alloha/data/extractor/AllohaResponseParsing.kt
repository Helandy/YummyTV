package su.afk.yummy.tv.source.alloha.data.extractor

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.feature.player.extractor.common.optBoolean
import su.afk.yummy.tv.feature.player.extractor.common.optJsonArray
import su.afk.yummy.tv.feature.player.extractor.common.optJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.optString
import su.afk.yummy.tv.feature.player.extractor.common.optStringOrNull

private const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR

internal data class AllohaParsedSources(
    val audioTracks: List<AllohaAudioTrack>,
    val subtitles: List<AllohaSubtitleTrack>,
)

internal fun parseSources(
    responseJson: String,
    analytics: AnalyticsTracker,
    pickMirror: (mirrors: List<String>) -> String = { it.first() },
): AllohaParsedSources {
    val root = Json.parseToJsonElement(responseJson).jsonObject
    val sources = root.optJsonArray("hlsSource")
        ?: throw AllohaSourceUnavailableException("hlsSource is missing")

    val audioTracks = buildList {
        for (index in 0 until sources.size) {
            val source = sources.optJsonObject(index) ?: continue
            val quality = source.optJsonObject("quality") ?: continue
            val qualities = linkedMapOf<String, String>()
            quality.keys.forEach { label ->
                val mirrors = (quality.optStringOrNull(label) ?: return@forEach)
                    .split(" or ")
                    .map { it.trim().normalizeStreamUrl() }
                    .filter(String::isNotBlank)
                if (mirrors.isEmpty()) return@forEach
                val key = label.normalizeQualityLabel()
                if (!qualities.containsKey(key)) qualities[key] = pickMirror(mirrors)
            }
            if (qualities.isEmpty()) continue
            val sorted = qualities.entries
                .sortedBy { it.key.filter(Char::isDigit).toIntOrNull() ?: 0 }
                .associateTo(linkedMapOf()) { it.toPair() }
            add(
                AllohaAudioTrack(
                    id = source.optStringOrNull("audioId") ?: index.toString(),
                    label = source.optStringOrNull("label")?.trim()
                        ?.takeIf(String::isNotBlank)
                        ?: "#${index + 1}",
                    isDefault = source.optBoolean("default"),
                    qualities = sorted,
                )
            )
        }
    }
    if (audioTracks.isEmpty()) throw AllohaSourceUnavailableException("no HLS qualities found")

    val subtitles = buildList {
        val tracks = root.optJsonArray("tracks") ?: return@buildList
        for (index in 0 until tracks.size) {
            val entry = tracks.optJsonObject(index) ?: continue
            if (!entry.optString("kind").equals("captions", ignoreCase = true)) continue
            val src = entry.optStringOrNull("src")?.normalizeStreamUrl()
                ?.takeIf(String::isNotBlank)
                ?: continue
            add(
                AllohaSubtitleTrack(
                    label = entry.optStringOrNull("label")?.trim()
                        ?.takeIf(String::isNotBlank)
                        ?: "#${index + 1}",
                    url = src,
                    language = entry.optStringOrNull("language"),
                    format = src.substringBefore('?').substringAfterLast('.', "")
                        .lowercase()
                        .takeIf(String::isNotBlank),
                )
            )
        }
    }

    analytics.log(LOG_TAG) {
        "bnsi audioTracks=${audioTracks.map(AllohaAudioTrack::label)} " +
            "subtitles=${subtitles.map(AllohaSubtitleTrack::label)}"
    }
    return AllohaParsedSources(audioTracks = audioTracks, subtitles = subtitles)
}

internal fun String.normalizeStreamUrl(): String = if (startsWith("//")) "https:$this" else this

private fun String.normalizeQualityLabel(): String =
    trim().let { if (it.endsWith("p")) it else "${it}p" }

private val ERROR_PAGE_STYLE_OR_SCRIPT = Regex("(?is)<(style|script)\\b.*?</\\1>")
private val ERROR_PAGE_HTML_TAG = Regex("<[^>]+>")
private val ERROR_PAGE_WHITESPACE = Regex("\\s+")
private val ERROR_PAGE_TITLE = Regex("^(?:Ошибка!\\s*)+")
private const val ERROR_PAGE_REASON_LENGTH = 100

internal fun allohaErrorPageReason(html: String): String? =
    html.replace(ERROR_PAGE_STYLE_OR_SCRIPT, " ")
        .replace(ERROR_PAGE_HTML_TAG, " ")
        .replace(ERROR_PAGE_WHITESPACE, " ")
        .trim()
        .replace(ERROR_PAGE_TITLE, "")
        .trim()
        .take(ERROR_PAGE_REASON_LENGTH)
        .takeIf { it.isNotEmpty() }
