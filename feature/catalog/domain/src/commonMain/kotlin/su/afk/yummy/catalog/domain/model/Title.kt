package su.afk.yummy.catalog.domain.model

data class Title(
    val id: Int,
    val name: String,
    val poster: String?,
    val year: String,
    val description: String,
    val malId: Int? = null,
    val rating: Double? = null,
    val type: String? = null,
    val status: String? = null,
    val episodesAired: Int? = null,
    val episodesTotal: Int? = null,
)
