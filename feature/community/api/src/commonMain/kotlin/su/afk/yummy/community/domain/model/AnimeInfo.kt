package su.afk.yummy.community.domain.model

data class AnimeInfo(
    val type: String,
    val rating: String,
    val genres: List<String>,
    val studios: List<String>,
    val episodes: Int,
    val aired: Int,
    val status: String,
    val alternateTitles: List<String>,
    val creators: List<String>,
    val comments: Int,
    val reviews: Int,
)
