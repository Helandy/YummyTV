package su.afk.yummy.catalog.domain.model

data class Episode(val number: String, val dub: String, val provider: String, val url: String, val videoId: Int = 0, val remoteSeconds: Int = 0)
