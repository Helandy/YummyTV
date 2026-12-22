package su.afk.yummy.tv.data.account.dto.video

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Ответ `PUT | DELETE /video/{video_id}/subscribe`.
 * yani отдаёт объект `{"subscribed": true/false}` (раньше был boolean `true`).
 */
@Serializable
data class YaniVideoSubscribeResponseDto(
    val response: JsonElement? = null,
)
