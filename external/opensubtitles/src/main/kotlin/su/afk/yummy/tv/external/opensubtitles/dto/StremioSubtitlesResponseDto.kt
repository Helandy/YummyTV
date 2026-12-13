package su.afk.yummy.tv.external.opensubtitles.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class StremioSubtitlesResponseDto(
    val subtitles: List<StremioSubtitleDto> = emptyList(),
)

@Serializable
internal data class StremioSubtitleDto(
    val id: String = "",
    val url: String = "",
    val lang: String = "",
    val subtitleFileName: String? = null,
    val movieReleaseName: String? = null,
    val releaseGroup: String? = null,
    val fpsMilli: Int? = null,
)
