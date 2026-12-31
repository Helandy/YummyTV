package su.afk.yummy.tv.data.update.network

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import su.afk.yummy.tv.data.update.UpdateConfig
import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.data.update.dto.GitHubReleasePage

internal class GitHubReleaseParser : ReleaseHtmlParser {
    private val repository = "/${UpdateConfig.GITHUB_OWNER}/${UpdateConfig.GITHUB_REPO}"
    private val releases = "$repository/releases"
    private val tagPattern = Regex("""[vb]?\d+(?:\.\d+)*(?:-[\w.-]+)?""")

    // На странице отдельного релиза GitHub не выводит секцию списка.
    override fun latest(html: String): GitHubReleaseDto = parseRelease(Jsoup.parse(html))

    override fun page(html: String): GitHubReleasePage {
        val document = Jsoup.parse(html)
        val items = document.select("section[data-release-anchor]").map(::parseRelease)
        require(items.isNotEmpty())
        val hasNext = document.select("a[rel=next]").any { it.attr("href").contains("$releases?page=") }
        return GitHubReleasePage(items, hasNext)
    }

    // Доверяем только вложениям текущего тега, ссылки из описания не используем.
    override fun apk(
        html: String,
        tag: String,
    ): GitHubReleaseDto.Asset? {
        val paths = Jsoup.parse(html).select("a[href]").map { it.attr("href").removePrefix(ORIGIN) }
        val prefix = "$releases/download/$tag/"
        require(paths.any { it.startsWith(prefix) || it.startsWith("$repository/archive/refs/tags/$tag.") })
        return paths.firstOrNull {
            it.startsWith(prefix) && '/' !in it.removePrefix(prefix) && it.endsWith(".apk", ignoreCase = true)
        }?.let { GitHubReleaseDto.Asset(ORIGIN + it) }
    }

    private fun parseRelease(root: Element): GitHubReleaseDto {
        val fragment = root.select("include-fragment[src*=/releases/expanded_assets/]").single()
        val tag = fragment.attr("src").removePrefix(ORIGIN).removePrefix("$releases/expanded_assets/")
        require(tagPattern.matches(tag))
        val date = requireNotNull(root.selectFirst("relative-time[datetime]")).attr("datetime")
        val body = root.selectFirst("[data-test-selector=body-content], .markdown-body")
        return GitHubReleaseDto(
            tagName = tag,
            needsAssetLookup = true,
            publishedAt = date,
            prerelease = root.select(".Label").any { it.text().equals("Pre-release", ignoreCase = true) },
            body = body?.let(::changelog),
        )
    }

    // Сохраняем границы абзацев и пунктов при переходе от HTML к обычному тексту.
    private fun changelog(body: Element): String {
        body.select("li").forEach { it.prependText("• ") }
        body.select("p, li, h1, h2, h3, h4, blockquote, pre").forEach {
            it.prependText("\n")
            it.appendText("\n")
        }
        return body.wholeText().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    companion object {
        const val ORIGIN = UpdateConfig.ORIGIN
    }
}
