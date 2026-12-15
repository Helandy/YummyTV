package su.afk.yummy.tv.source.zetflix.data.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget
import java.net.URI

private val quality = Regex("""\[(\d{3,4})p]([^,\s]+)""")
private val playerFile = Regex("""\bfile\s*:\s*(\[.*])\s*,?\s*$""", RegexOption.MULTILINE)

// PlayerJS повторяет название озвучки для каждой серии. При неоднозначности не выбираем первую попавшуюся.
internal fun parseZetflixPlaylist(script: String, target: ZetflixTarget): LinkedHashMap<String, String> {
    val raw = playerFile.find(script)?.groupValues?.get(1) ?: return linkedMapOf()
    val files = runCatching {
        Json.parseToJsonElement(raw.replace(",]", "]")).jsonArray.flatMap { item ->
            val voice = item.jsonObject
            if (voice["title"]?.jsonPrimitive?.content?.trim() != target.dubbing) return@flatMap emptyList()
            voice["folder"]?.jsonArray?.mapNotNull { child ->
                val row = child.jsonObject
                val number = row["comment"]?.jsonPrimitive?.content?.trim()?.substringBefore(' ')
                row["file"]?.jsonPrimitive?.content?.takeIf { number == target.episode }
            } ?: listOfNotNull(voice["file"]?.jsonPrimitive?.content?.takeIf { target.season == 0 })
        }.distinct().singleOrNull()
    }.getOrNull() ?: return linkedMapOf()
    return quality.findAll(files).map { match ->
        val (height, url) = match.destructured
        height.toInt() to url
    }
        .filter { (_, url) -> runCatching {
            val uri = URI(url)
            uri.scheme == "https" && uri.host == "prosto.hdvideobox.me" && uri.userInfo == null && uri.port == -1
        }.getOrDefault(false) }
        .sortedBy { it.first }.associateTo(linkedMapOf()) { (height, url) -> "${height}p" to url }
}
