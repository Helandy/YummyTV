package su.afk.yummy.tv.data.pages.mapper

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import su.afk.yummy.tv.domain.pages.model.SitePage
import su.afk.yummy.tv.domain.pages.model.SitePageEmptyException

internal fun JsonElement.findString(keys: Set<String>): String? = when (this) {
    is JsonObject -> {
        entries.firstNotNullOfOrNull { (key, value) ->
            value.takeIf { key.lowercase() in keys }?.let { (it as? JsonPrimitive)?.contentOrNull }
        } ?: values.filterNot { it is JsonPrimitive }
            .firstNotNullOfOrNull { value -> value.findString(keys) }
    }

    is JsonArray -> firstNotNullOfOrNull { value -> value.findString(keys) }
    else -> null
}

internal fun parsePage(
    body: String,
    plainText: (String) -> String,
): SitePage {
    val root = Json.parseToJsonElement(body)
    val payload = (root as? JsonObject)?.get("response") ?: root
    val rawText = (payload as? JsonPrimitive)?.contentOrNull
        ?: payload.findString(CONTENT_KEYS)
    val text = rawText?.let(plainText)?.trim().orEmpty()
    if (text.isBlank()) throw SitePageEmptyException()
    return SitePage(
        title = payload.findString(TITLE_KEYS)?.let(plainText)?.trim().orEmpty(),
        text = text,
    )
}

private val TITLE_KEYS = setOf("title", "name", "header")
private val CONTENT_KEYS = setOf("text_html", "html", "content", "text", "body")
