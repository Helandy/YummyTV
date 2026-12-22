package su.afk.yummy.tv.feature.community.ui.mobile.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.community.model.CommunitySection
import su.afk.yummy.tv.feature.community.resources.Res
import su.afk.yummy.tv.feature.community.resources.community_section_about
import su.afk.yummy.tv.feature.community.resources.community_section_chat
import su.afk.yummy.tv.feature.community.resources.community_section_collections
import su.afk.yummy.tv.feature.community.resources.community_section_friends
import su.afk.yummy.tv.feature.community.resources.community_section_glossary
import su.afk.yummy.tv.feature.community.resources.community_section_reviews
import su.afk.yummy.tv.feature.community.resources.community_section_schedule
import su.afk.yummy.tv.feature.community.resources.community_section_users

/** Иконка плитки раздела. */
internal fun CommunitySection.icon(): ImageVector = when (this) {
    CommunitySection.REVIEWS -> Icons.Filled.RateReview
    CommunitySection.COLLECTIONS -> Icons.Filled.CollectionsBookmark
    CommunitySection.SCHEDULE -> Icons.Filled.DateRange
    CommunitySection.CHAT -> Icons.Filled.Forum
    CommunitySection.FRIENDS -> Icons.Filled.People
    CommunitySection.USERS -> Icons.Filled.PersonSearch
    CommunitySection.ABOUT -> Icons.Filled.Info
    CommunitySection.GLOSSARY -> Icons.Filled.MenuBook
}

/** Подпись плитки раздела. */
internal fun CommunitySection.titleRes(): StringResource = when (this) {
    CommunitySection.REVIEWS -> Res.string.community_section_reviews
    CommunitySection.COLLECTIONS -> Res.string.community_section_collections
    CommunitySection.SCHEDULE -> Res.string.community_section_schedule
    CommunitySection.CHAT -> Res.string.community_section_chat
    CommunitySection.FRIENDS -> Res.string.community_section_friends
    CommunitySection.USERS -> Res.string.community_section_users
    CommunitySection.ABOUT -> Res.string.community_section_about
    CommunitySection.GLOSSARY -> Res.string.community_section_glossary
}
