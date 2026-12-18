package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.feature.comments.ICommentsNavigator

internal class DesktopCommentsNavigator : ICommentsNavigator {
    override fun getCommentsDest(
        targetType: CommentTargetType,
        targetId: Int,
        totalCount: Int?,
        showDetailsAction: Boolean,
    ): NavKey = DesktopNavKey.Comments(targetType, targetId, totalCount, showDetailsAction)
}
