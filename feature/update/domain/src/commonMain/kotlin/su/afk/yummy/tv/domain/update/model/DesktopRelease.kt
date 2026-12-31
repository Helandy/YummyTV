package su.afk.yummy.tv.domain.update.model

data class DesktopRelease(
    val version: String,
    val url: String,
    val hasInstaller: Boolean,
)
