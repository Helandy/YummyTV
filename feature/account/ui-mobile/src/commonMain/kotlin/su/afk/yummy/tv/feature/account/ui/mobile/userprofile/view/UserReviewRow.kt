package su.afk.yummy.tv.feature.account.ui.mobile.userprofile.view

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserReviewSummary
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_review
@Composable
internal fun UserReviewRow(
    item: UserReviewSummary,
    onClick: () -> Unit,
) {
    UserProfileMediaRow(
        imageUrl = item.animePosterUrl,
        title = item.animeTitle.ifBlank { stringResource(Res.string.user_profile_review) },
        subtitle = item.textPreview,
        onClick = onClick.takeIf { item.id > 0 },
    )
}
