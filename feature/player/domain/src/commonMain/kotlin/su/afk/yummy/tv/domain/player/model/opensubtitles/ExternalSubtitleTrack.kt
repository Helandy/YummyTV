package su.afk.yummy.tv.domain.player.model.opensubtitles

/** Локально скачанная дорожка внешних субтитров (например, из OpenSubtitles), готовая для Media3. */
data class ExternalSubtitleTrack(
    val id: String,
    val label: String,
    val localFileUri: String,
    val language: String?,
    val format: String = "srt",
)
