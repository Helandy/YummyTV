package su.afk.yummy.tv.data.update.network

import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.data.update.dto.GitHubReleasePage

internal interface ReleaseHtmlParser {
    fun latest(html: String): GitHubReleaseDto
    fun page(html: String): GitHubReleasePage
    fun apk(
        html: String,
        tag: String,
    ): GitHubReleaseDto.Asset?
}
