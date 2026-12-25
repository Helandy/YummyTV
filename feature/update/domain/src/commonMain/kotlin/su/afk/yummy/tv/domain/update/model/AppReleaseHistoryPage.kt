package su.afk.yummy.tv.domain.update.model

data class AppReleaseHistoryPage(
    val items: List<AppReleaseNotes>,
    val hasNext: Boolean,
)
