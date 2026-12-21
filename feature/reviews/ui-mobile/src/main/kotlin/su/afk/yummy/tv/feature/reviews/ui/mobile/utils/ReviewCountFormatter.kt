package su.afk.yummy.tv.feature.reviews.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_count_millions
import su.afk.yummy.tv.feature.reviews.resources.review_count_thousands
@Composable
internal fun Int.displayCompactReviewCount(): String {
    val compact = toCompactCount()
    return when {
        compact.endsWith("K") -> stringResource(
            Res.string.review_count_thousands,
            compact.dropLast(1),
        )

        compact.endsWith("M") -> stringResource(
            Res.string.review_count_millions,
            compact.dropLast(1),
        )

        else -> compact
    }
}
