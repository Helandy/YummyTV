package su.afk.yummy.tv.domain.player.model.opensubtitles

/** Найденная дорожка субтитров из OpenSubtitles v3. */
data class OpenSubtitlesItem(
    val id: String,
    val url: String,
    val languageCode: String,
    val label: String,
    val fileName: String? = null,
    val releaseGroup: String? = null,
    val fpsMilli: Int? = null,
)
