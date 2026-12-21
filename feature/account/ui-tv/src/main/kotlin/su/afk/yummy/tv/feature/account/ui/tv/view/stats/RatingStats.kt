package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserRatingStat
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_stats_ratings
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@Composable
internal fun RatingStats(ratingsByValue: Map<Int, UserRatingStat>) {
    StatSection(title = stringResource(Res.string.account_stats_ratings)) {
        val max = ratingsByValue.values.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        (1..10).forEach { rating ->
            val count = ratingsByValue[rating]?.count ?: 0
            StatBar(label = rating.toString(), valueLabel = count.toString(), fraction = count.toFloat() / max)
        }
    }
}
