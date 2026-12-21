package su.afk.yummy.tv.feature.reviews.ui.tv.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.reviews.model.ReviewStatus
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_approved
import su.afk.yummy.tv.feature.reviews.resources.review_declined
import su.afk.yummy.tv.feature.reviews.resources.review_waiting
@Composable
internal fun ReviewStatus.reviewStatusLabel(): String = when (this) {
    ReviewStatus.APPROVED -> stringResource(Res.string.review_approved)
    ReviewStatus.WAITING -> stringResource(Res.string.review_waiting)
    ReviewStatus.DECLINED -> stringResource(Res.string.review_declined)
}

@Composable
internal fun ReviewStatus.reviewStatusColor(): Color = when (this) {
    ReviewStatus.APPROVED -> MaterialTheme.colorScheme.primary
    ReviewStatus.WAITING -> MaterialTheme.colorScheme.tertiary
    ReviewStatus.DECLINED -> MaterialTheme.colorScheme.error
}
