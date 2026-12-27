package su.afk.yummy.tv.feature.community.ui.desktop.utils

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.action_friends
import su.afk.yummy.tv.core.designsystem.desktop.action_users
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collections
import su.afk.yummy.tv.core.designsystem.desktop.desktop_glossary_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_schedule
import su.afk.yummy.tv.core.designsystem.desktop.site_pages_title
import su.afk.yummy.tv.feature.community.model.CommunitySection
import su.afk.yummy.tv.feature.messages.resources.Res as MessagesRes
import su.afk.yummy.tv.feature.messages.resources.messages_title

internal fun CommunitySection.desktopLabelRes(): StringResource = when (this) {
    CommunitySection.ABOUT -> Res.string.site_pages_title
    CommunitySection.REVIEWS -> Res.string.community_reviews
    CommunitySection.CHAT -> MessagesRes.string.messages_title
    CommunitySection.COLLECTIONS -> Res.string.desktop_collections
    CommunitySection.USERS -> Res.string.action_users
    CommunitySection.GLOSSARY -> Res.string.desktop_glossary_title
    CommunitySection.FRIENDS -> Res.string.action_friends
    CommunitySection.SCHEDULE -> Res.string.desktop_schedule
}

internal fun CommunitySection.desktopIcon(): ImageVector = when (this) {
    CommunitySection.ABOUT -> DesktopIcons.Info
    CommunitySection.REVIEWS -> DesktopIcons.Star
    CommunitySection.CHAT -> DesktopIcons.Chat
    CommunitySection.COLLECTIONS -> DesktopIcons.Library
    CommunitySection.USERS -> DesktopIcons.Users
    CommunitySection.GLOSSARY -> DesktopIcons.Book
    CommunitySection.FRIENDS -> DesktopIcons.Account
    CommunitySection.SCHEDULE -> DesktopIcons.Schedule
}

internal fun CommunitySection.desktopTestTag(): String = when (this) {
    CommunitySection.CHAT -> "communityMessages"
    CommunitySection.REVIEWS -> "communityReviews"
    else -> "community_$name"
}
