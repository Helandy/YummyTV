package su.afk.yummy.tv.source.dreamerscast.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class AvailabilityDto(val sources: List<SourceDto> = emptyList())

@Serializable
internal data class SourceDto(
    val sourceId: String = "",
    val url: String = "",
    val episodesAvailable: Int? = null,
)
