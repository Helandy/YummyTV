package su.afk.yummy.tv.external.opensubtitles.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CinemetaCatalogResponseDto(
    val metas: List<CinemetaMetaDto> = emptyList(),
)

@Serializable
internal data class CinemetaMetaDto(
    val id: String = "",
    @SerialName("imdb_id")
    val imdbId: String? = null,
    val type: String? = null,
    val name: String = "",
    val releaseInfo: String? = null,
)
