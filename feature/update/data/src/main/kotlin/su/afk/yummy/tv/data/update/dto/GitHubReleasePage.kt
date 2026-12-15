package su.afk.yummy.tv.data.update.dto

internal data class GitHubReleasePage(
    val releases: List<GitHubReleaseDto>,
    val hasNext: Boolean,
)
