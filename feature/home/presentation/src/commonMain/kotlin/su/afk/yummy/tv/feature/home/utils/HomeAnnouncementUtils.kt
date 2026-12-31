package su.afk.yummy.tv.feature.home.utils

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import su.afk.yummy.tv.domain.update.utils.compareVersions
import su.afk.yummy.tv.feature.home.model.HomeAnnouncement

private const val VERSION_PATTERN = """[0-9]+(?:\.[0-9]+)*(?:-beta)?"""
private val announcementVersion = Regex(VERSION_PATTERN)
private val announcementVersionRule = Regex("""(<=|>=|<|>|=)\s*($VERSION_PATTERN)""")

/** Проверяет правило до сравнения, чтобы опечатка в версии не расширила аудиторию. */
internal fun matchesAnnouncementVersion(
    currentVersion: String,
    rule: String,
): Boolean {
    val (operator, targetVersion) = announcementVersionRule.matchEntire(rule.trim())?.destructured ?: return false
    val current = currentVersion.trim()
    if (!current.isAnnouncementVersion() || !targetVersion.isAnnouncementVersion()) return false

    val comparison = compareVersions(current, targetVersion)
    return when (operator) {
        "<" -> comparison < 0
        "<=" -> comparison <= 0
        "=" -> comparison == 0
        ">=" -> comparison >= 0
        ">" -> comparison > 0
        else -> false
    }
}

private fun String.isAnnouncementVersion(): Boolean =
    announcementVersion.matches(this) && substringBefore('-').split('.').all { it.toIntOrNull() != null }

/** Возвращает объявление только из корректного конфига для установленной версии. */
internal fun parseTargetedAnnouncement(
    config: String,
    currentVersion: String,
): HomeAnnouncement? {
    val payload = try {
        Json.parseToJsonElement(config) as? JsonObject ?: return null
    } catch (_: SerializationException) {
        return null
    }

    val id = payload.nonBlankString("id") ?: return null
    val message = payload.nonBlankString("message") ?: return null
    val rule = payload.nonBlankString("versionRule") ?: return null
    if (!matchesAnnouncementVersion(currentVersion, rule)) return null

    return HomeAnnouncement(
        id = id,
        message = message,
        title = payload.nonBlankString("title"),
        buttonText = payload.nonBlankString("button"),
    )
}

private fun JsonObject.nonBlankString(key: String): String? =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.ifBlank { null }
