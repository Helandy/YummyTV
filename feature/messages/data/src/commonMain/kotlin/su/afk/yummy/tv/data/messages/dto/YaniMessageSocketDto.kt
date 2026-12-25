package su.afk.yummy.tv.data.messages.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class YaniMessageSocketEnvelopeDto(
    val message: YaniMessageDto? = null,
)

@Serializable
internal data class YaniMessageReadSocketDto(
    @SerialName("user_id") val userId: Int = 0,
    @SerialName("is_owner") val isOwner: Boolean = false,
)
