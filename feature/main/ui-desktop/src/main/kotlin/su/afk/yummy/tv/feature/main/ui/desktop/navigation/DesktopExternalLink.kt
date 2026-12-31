package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import su.afk.yummy.tv.feature.details.utils.desktopAnimeSiteSlug
import java.net.URI

internal sealed interface DesktopExternalLink {
    data class Title(val slug: String) : DesktopExternalLink
    data class Continue(val id: Int) : DesktopExternalLink
}

internal fun parseDesktopLink(input: String): DesktopExternalLink? {
    val siteSlug = desktopAnimeSiteSlug(input)
    if (siteSlug != null) return DesktopExternalLink.Title(siteSlug)
    val uri = runCatching { URI(input) }.getOrNull()
        ?.takeIf { it.scheme == "yummytv" && it.userInfo == null && it.port == -1 }
        ?: return null
    val value = uri.path?.removePrefix("/") ?: return null
    return when (uri.host) {
        "continue" -> value.toIntOrNull()?.takeIf { it > 0 }?.let { DesktopExternalLink.Continue(it) }
        "title" -> value.takeIf { it.matches(Regex("[\\p{L}0-9_-]{1,255}")) }?.let { DesktopExternalLink.Title(it) }
        else -> null
    }
}
