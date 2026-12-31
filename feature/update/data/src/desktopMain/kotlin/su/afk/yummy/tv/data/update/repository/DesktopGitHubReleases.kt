package su.afk.yummy.tv.data.update.repository

import su.afk.yummy.tv.data.update.mapper.domainVersion
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.domain.update.model.DesktopRelease
import su.afk.yummy.tv.domain.update.repository.DesktopReleaseRepository
import su.afk.yummy.tv.domain.update.utils.compareVersions
import java.net.URI

internal class DesktopGitHubReleases(private val source: GitHubReleaseSource) : DesktopReleaseRepository {
    override suspend fun latest(includeBeta: Boolean): DesktopRelease {
        val stable = if (includeBeta) null else source.latest()
        val dto = stable ?: source.page(1).releases.filterNot { it.draft }
            .maxWithOrNull { a, b -> compareVersions(a.domainVersion(), b.domainVersion()) } ?: error("No releases")
        require(!dto.draft && dto.tagName.matches(Regex("[a-zA-Z0-9._-]+")))
        val url =
            desktopInstaller(
                dto.assets.map {
                    it.browserDownloadUrl
                },
                System.getProperty("os.name"),
                System.getProperty("os.arch"),
            )
        return DesktopRelease(
            dto.domainVersion(),
            url ?: "https://github.com/Helandy/YummyTV/releases/tag/${dto.tagName}",
            url != null,
        )
    }
}

internal fun desktopInstaller(
    links: List<String>,
    os: String,
    arch: String,
): String? {
    val extensions = when {
        os.startsWith("Mac") -> listOf(".dmg", ".pkg")
        os.startsWith("Windows") -> listOf(".msi", ".exe")
        os.startsWith("Linux") -> listOf(".deb", ".rpm", ".appimage")
        else -> return null
    }
    val arm = arch.lowercase() in setOf("arm64", "aarch64")
    return links.firstOrNull { link ->
        val uri = runCatching { URI(link) }.getOrNull() ?: return@firstOrNull false
        val path = uri.path.orEmpty().lowercase()
        val name = path.substringAfterLast('/')
        uri.scheme == "https" && uri.host == "github.com" && uri.userInfo == null &&
            path.startsWith("/helandy/yummytv/releases/download/") && extensions.any { name.endsWith(it) } &&
            (if (arm) listOf("x64", "x86", "amd64") else listOf("aarch64", "arm64")).none { it in name }
    }
}
