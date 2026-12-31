package su.afk.yummy.tv.source.anilibria.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AniLibriaExternalIdDto(val id: Int? = null)

@Serializable
data class AniLibriaNameDto(
    val main: String? = null,
    val english: String? = null,
    val alternative: String? = null,
)

@Serializable
data class AniLibriaSkipDto(
    val start: Double? = null,
    val stop: Double? = null,
)

@Serializable
data class AniLibriaEpisodeDto(
    val ordinal: Double? = null,
    val name: String? = null,
    @SerialName("hls_480")
    val hls480: String? = null,
    @SerialName("hls_720")
    val hls720: String? = null,
    @SerialName("hls_1080")
    val hls1080: String? = null,
    val duration: Int? = null,
    val opening: AniLibriaSkipDto? = null,
)

/** Ответ `/anime/releases/{id}`. */
@Serializable
data class AniLibriaReleaseDto(
    val id: Int = 0,
    val mal: AniLibriaExternalIdDto? = null,
    val name: AniLibriaNameDto? = null,
    val episodes: List<AniLibriaEpisodeDto> = emptyList(),
)
