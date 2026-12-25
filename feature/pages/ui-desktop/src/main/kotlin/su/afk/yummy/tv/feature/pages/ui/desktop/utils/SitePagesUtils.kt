package su.afk.yummy.tv.feature.pages.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.domain.pages.model.SitePageType

internal fun SitePageType.desktopTitle(): StringResource = when (this) {
    SitePageType.FAQ -> Res.string.site_page_faq
    SitePageType.ABOUT_SITE -> Res.string.site_page_about
    SitePageType.RULES -> Res.string.site_page_rules
    SitePageType.REVIEW_RULES -> Res.string.site_page_review_rules
    SitePageType.COLLECTIONS_RULES -> Res.string.site_page_collections_rules
    SitePageType.POST_RULES -> Res.string.site_page_post_rules
    SitePageType.EDIT_RULES -> Res.string.site_page_edit_rules
    SitePageType.PRIVACY -> Res.string.site_page_privacy
    SitePageType.COPYRIGHT -> Res.string.site_page_copyright
    SitePageType.WANT_TO_HELP -> Res.string.site_page_help
}
