package su.afk.yummy.tv.source.aniboom.data.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val DATA_PARAMETERS = Regex("data-parameters=\"([^\"]*)\"")
private val HTML_TITLE = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val parser = Json { ignoreUnknownKeys = true }
private const val MAX_TITLE_DIAGNOSTIC_LENGTH = 60

/** Адрес эмбеда серии; `parent` не нужен, а `Referer: https://animego.me/` обязателен (без него 404). */
internal fun aniboomEmbedUrl(aniboomId: String, episode: Int, translation: Int): String =
    "https://aniboom.one/embed/$aniboomId?episode=$episode&translation=$translation&episodes=1"

internal const val ANIBOOM_REFERER = "https://animego.me/"

internal data class AniboomMediaLink(
    val url: String,
    val isHls: Boolean,
)

/**
 * Мастер-плейлист HLS из страницы эмбеда: `<video data-parameters="{…,&quot;hls&quot;:&quot;{\"src\":…}&quot;}">`.
 * Поле `hls` — JSON, вложенный строкой (или объект). `null`, если разметка не та или ссылки нет.
 */
internal fun parseAniboomHlsUrl(html: String): String? =
    parseAniboomEmbedMedia(html)?.takeIf { it.isHls }?.url

/**
 * Извлекает ссылку на поток напрямую из `data-parameters` (старый формат эмбеда).
 * Приоритет: `hls` → `fallbackHls` → `dash` → `fallbackDash`.
 */
internal fun parseAniboomEmbedMedia(html: String): AniboomMediaLink? {
    val parameters = parseDataParameters(html) ?: return null
    return extractMediaLink(parameters)
}

/**
 * Извлекает `sourceEndpoint` из `data-parameters` (новый 2-шаговый протокол AniBoom,
 * где ссылки на `hls`/`dash` отдаются отдельным `POST` на этот URL).
 */
internal fun parseAniboomSourceEndpoint(html: String): String? {
    val parameters = parseDataParameters(html) ?: return null
    val endpoint = parameters["sourceEndpoint"]?.jsonPrimitive?.contentOrNull?.trim()
    return endpoint?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
}

/**
 * Извлекает ссылку на поток из JSON-ответа `POST sourceEndpoint`.
 * Приоритет: `hls` → `fallbackHls` → `dash` → `fallbackDash`.
 */
internal fun parseAniboomSourcesJson(json: String): AniboomMediaLink? {
    val root = runCatching { parser.parseToJsonElement(json) as? JsonObject }.getOrNull() ?: return null
    return extractMediaLink(root)
}

/** Краткая диагностика причины, почему в HTML эмбеда не нашлось ни потоков, ни `sourceEndpoint`. */
internal fun diagnoseAniboomMissingMedia(html: String): String {
    val raw = DATA_PARAMETERS.find(html)?.groupValues?.get(1)
    if (raw == null) {
        val title = HTML_TITLE.find(html)?.groupValues?.get(1)
            ?.let(::unescapeHtml)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(MAX_TITLE_DIAGNOSTIC_LENGTH)
            ?.takeIf { it.isNotEmpty() }
        return if (title != null) "no data-parameters (title=$title)" else "no data-parameters"
    }
    return if (parseDataParameters(html) == null) {
        "invalid data-parameters json"
    } else {
        "no hls/dash/sourceEndpoint"
    }
}

private fun parseDataParameters(html: String): JsonObject? {
    val raw = DATA_PARAMETERS.find(html)?.groupValues?.get(1) ?: return null
    return runCatching { parser.parseToJsonElement(unescapeHtml(raw)).jsonObject }.getOrNull()
}

private fun extractMediaLink(root: JsonObject): AniboomMediaLink? {
    extractMediaSrc(root["hls"])?.let { return AniboomMediaLink(it, isHls = true) }
    extractMediaSrc(root["fallbackHls"])?.let { return AniboomMediaLink(it, isHls = true) }
    extractMediaSrc(root["dash"])?.let { return AniboomMediaLink(it, isHls = false) }
    extractMediaSrc(root["fallbackDash"])?.let { return AniboomMediaLink(it, isHls = false) }
    return null
}

private fun extractMediaSrc(element: JsonElement?): String? {
    val obj = when (element) {
        is JsonObject -> element
        is JsonPrimitive -> {
            val raw = element.contentOrNull?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: return null
            runCatching { parser.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        }
        else -> null
    } ?: return null
    val src = obj["src"]?.jsonPrimitive?.contentOrNull?.trim()
    return src?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
}

private fun unescapeHtml(value: String): String = value
    .replace("&quot;", "\"").replace("&#039;", "'").replace("&#x27;", "'")
    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
