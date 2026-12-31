package su.afk.yummy.tv.source.dreamerscast.domain.model

data class Episode(
    val number: String,
    val dub: String,
    val provider: String,
    val url: String,
    val videoId: Int = 0,
    val remoteSeconds: Int = 0,
)
