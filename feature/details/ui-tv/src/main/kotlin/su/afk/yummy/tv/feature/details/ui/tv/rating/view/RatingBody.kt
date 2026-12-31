package su.afk.yummy.tv.feature.details.ui.tv.rating.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.domain.account.model.AnimeListStats
import su.afk.yummy.tv.domain.account.model.AnimeRatingSummary
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_rating_delete
import su.afk.yummy.tv.feature.details.resources.details_rating_not_set
import su.afk.yummy.tv.feature.details.resources.details_your_rating
@Composable
internal fun RatingBody(
    ratingSummary: AnimeRatingSummary,
    listStats: AnimeListStats,
    selectedUserRating: Int?,
    onRatingSelected: (Int) -> Unit,
    onRatingDeleted: () -> Unit,
    /** Во вкладке деталки фокус сам не забираем и фон не рисуем. */
    embedded: Boolean = false,
) {
    val ratingFocusRequesters = remember { List(10) { FocusRequester() } }
    LaunchedEffect(selectedUserRating) {
        if (embedded) return@LaunchedEffect
        val focusIndex = ((selectedUserRating ?: 10) - 1).coerceIn(0, 9)
        requestFocusUntilTimeout(ratingFocusRequesters[focusIndex])
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (embedded) {
                    Modifier
                } else {
                    Modifier.background(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                    )
                },
            )
            .padding(horizontal = TvScreenPadding.Horizontal, vertical = TvScreenPadding.Vertical),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.details_rating_button),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                selectedUserRating?.let { rating ->
                    RatingSummaryPill(
                        label = stringResource(Res.string.details_your_rating, rating),
                        highlight = rating.toString(),
                    )
                    RatingAction(
                        label = stringResource(Res.string.details_rating_delete),
                        onClick = onRatingDeleted,
                    )
                } ?: RatingSummaryPill(stringResource(Res.string.details_rating_not_set))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (rating in 1..10) {
                    RatingAction(
                        label = rating.toString(),
                        onClick = { onRatingSelected(rating) },
                        selected = selectedUserRating == rating,
                        focusRequester = ratingFocusRequesters[rating - 1],
                        modifier = Modifier.weight(1f),
                        compact = true,
                        icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    )
                }
            }

            RatingDistribution(
                distribution = ratingSummary.distribution,
                headerTrailing = {
                    ListStatsRow(listStats = listStats, modifier = Modifier.weight(1f))
                },
            )
        }
    }
}
