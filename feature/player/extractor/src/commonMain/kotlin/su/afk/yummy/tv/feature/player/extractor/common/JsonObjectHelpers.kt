package su.afk.yummy.tv.feature.player.extractor.common

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

fun JsonObject.optString(
    key: String,
    default: String = "",
): String {
    val element = this[key] ?: return default
    if (element is JsonNull) return default
    return (element as? JsonPrimitive)?.content ?: default
}

fun JsonObject.optStringOrNull(key: String): String? {
    val element = this[key] ?: return null
    if (element is JsonNull) return null
    return (element as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
}

fun JsonObject.optJsonObject(key: String): JsonObject? = this[key] as? JsonObject

fun JsonObject.optJsonArray(key: String): JsonArray? = this[key] as? JsonArray

fun JsonObject.optInt(
    key: String,
    default: Int = 0,
): Int {
    val element = this[key] as? JsonPrimitive ?: return default
    return element.intOrNull ?: default
}

fun JsonObject.optIntOrNull(key: String): Int? {
    val element = this[key] as? JsonPrimitive ?: return null
    return element.intOrNull
}

fun JsonObject.optLongOrNull(key: String): Long? {
    val element = this[key] as? JsonPrimitive ?: return null
    return element.longOrNull
}

fun JsonObject.optBoolean(
    key: String,
    default: Boolean = false,
): Boolean {
    val element = this[key] as? JsonPrimitive ?: return default
    return element.booleanOrNull ?: default
}

fun JsonArray.optJsonObject(index: Int): JsonObject? = getOrNull(index) as? JsonObject

fun JsonArray.optString(
    index: Int,
    default: String = "",
): String {
    val element = getOrNull(index) ?: return default
    if (element is JsonNull) return default
    return (element as? JsonPrimitive)?.content ?: default
}

fun JsonArray.optInt(
    index: Int,
    default: Int = 0,
): Int {
    val element = getOrNull(index) as? JsonPrimitive ?: return default
    return element.intOrNull ?: default
}
