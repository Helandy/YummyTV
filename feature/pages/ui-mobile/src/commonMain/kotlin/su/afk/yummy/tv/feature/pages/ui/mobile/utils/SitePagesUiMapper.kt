package su.afk.yummy.tv.feature.pages.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.pages.model.SitePageType
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.Res
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_about
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_collections_rules
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_copyright
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_edit_rules
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_faq
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_help
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_post_rules
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_privacy
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_review_rules
import su.afk.yummy.tv.feature.pages.ui.mobile.resources.site_page_rules

@Composable
internal fun SitePageType.title(): String = stringResource(
    when (this) {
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
    },
)
