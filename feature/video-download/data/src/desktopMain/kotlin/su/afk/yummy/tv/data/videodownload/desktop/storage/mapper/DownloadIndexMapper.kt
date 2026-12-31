package su.afk.yummy.tv.data.videodownload.desktop.storage.mapper

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Legacy UUIDs remain file names, including for partial downloads. Only numeric IDs leave storage. */
internal class DownloadIndexMapper {
    private val legacyNames = ConcurrentHashMap<Long, String>()

    fun fileName(id: Long): String = legacyNames[id] ?: id.toString()

    fun decode(text: String): List<DownloadTask> {
        val rows = Json.parseToJsonElement(text).jsonArray
        val used = mutableSetOf<Long>()
        val names = mutableSetOf<String>()
        return rows.mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            val key = row["id"] as? JsonPrimitive ?: return@mapNotNull null
            val legacy = if (key.isString) key.content else (row["legacyName"] as? JsonPrimitive)?.content
            val id = if (legacy != null) {
                val uuid = runCatching { UUID.fromString(legacy) }.getOrNull() ?: return@mapNotNull null
                if (uuid.toString() != legacy || !names.add(legacy)) return@mapNotNull null
                var candidate = key.longOrNull?.takeIf { it < 0 }
                    ?: ((uuid.mostSignificantBits xor uuid.leastSignificantBits) or Long.MIN_VALUE)
                while (candidate in used) candidate = if (candidate == -1L) Long.MIN_VALUE else candidate + 1
                legacyNames[candidate] = legacy
                candidate
            } else {
                key.longOrNull?.takeIf { it > 0 } ?: return@mapNotNull null
            }
            if (!used.add(id)) return@mapNotNull null
            Json.decodeFromJsonElement<DownloadTask>(JsonObject(row - "legacyName" + ("id" to JsonPrimitive(id))))
        }
    }

    fun encode(tasks: List<DownloadTask>): String = Json.encodeToString(
        tasks.map { task ->
            val row = Json.encodeToJsonElement(task).jsonObject
            val name = legacyNames[task.id]
            if (name == null) row else JsonObject(row + ("legacyName" to JsonPrimitive(name)))
        },
    )
}
