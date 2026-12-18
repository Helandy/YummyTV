package su.afk.yummy.tv.domain.videodownload.model

/** Локальная копия серии. Android использует ключ кэша, Desktop — URI проверенного файла. */
data class DownloadedEpisode(
    val animeId: Int,
    val episode: String,
    val dubbing: String,
    val id: Long = 0,
    val localUri: String? = null,
)
