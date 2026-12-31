package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.model.DetailsRatingOverview
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_full_rating_votes
import su.afk.yummy.tv.feature.details.resources.details_mobile_rate_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_rating_not_set
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_your_rating
import su.afk.yummy.tv.feature.details.ui.desktop.utils.labelRes
import java.util.Locale

/**
 * TV-блок «Рейтинг» (`DetailsRatingOverviewSection`):
 * средняя оценка ★, 10-столбцовая гистограмма голосов 1..10 и цветная полоса распределения по спискам.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsRatingOverviewSection(
    overview: DetailsRatingOverview?,
    userRating: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(150),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DesktopSectionHeader(
            title = stringResource(Res.string.details_rating_button),
            action = {
                TextButton(onClick = onClick) {
                    Text(
                        text = userRating?.let { stringResource(Res.string.details_your_rating, it.toString()) }
                            ?: stringResource(Res.string.details_mobile_rate_action),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("title_rating")
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
            shape = MaterialTheme.shapes.medium,
            color = if (hovered) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    if (overview != null && overview.votes > 0) {
                        val score = overview.average
                        val scoreColor = when {
                            score != null && score >= 8.0 -> YummySemanticColors.ScoreHigh
                            score != null && score >= 5.0 -> YummySemanticColors.ScoreMid
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Column(
                            modifier = Modifier.width(190.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "★ ${score?.let { String.format(Locale.US, "%.1f", it) } ?: "-"}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor,
                                maxLines = 1,
                            )
                            Text(
                                text = stringResource(
                                    Res.string.details_full_rating_votes,
                                    formatGrouped(overview.votes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RatingHistogram(
                            distribution = overview.distribution,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.details_mobile_rating_not_set),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (overview != null && overview.listCounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        overview.listCounts.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .weight(item.count.toFloat().coerceAtLeast(1f))
                                    .fillMaxHeight()
                                    .background(item.list.listAccentColor()),
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        overview.listCounts.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(item.list.listAccentColor()),
                                )
                                Text(
                                    text = stringResource(item.list.labelRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatGrouped(item.count),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingHistogram(
    distribution: List<Int>,
    modifier: Modifier = Modifier,
) {
    val max = distribution.maxOrNull()?.takeIf { it > 0 } ?: return
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        distribution.forEachIndexed { index, count ->
            val score = index + 1
            val fraction = (count.toFloat() / max).coerceAtLeast(0.08f)
            val barColor = when {
                score >= 8 -> YummySemanticColors.ScoreHigh
                score >= 5 -> YummySemanticColors.ScoreMid
                else -> YummySemanticColors.Dislike
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(fraction)
                    .background(
                        color = barColor.copy(alpha = if (count > 0) 0.9f else 0.2f),
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                    ),
            )
        }
    }
}

private fun UserAnimeList.listAccentColor(): Color = when (this) {
    UserAnimeList.WATCHING -> YummySemanticColors.StatusWatching
    UserAnimeList.PLANNED -> YummySemanticColors.StatusPlanned
    UserAnimeList.COMPLETED -> YummySemanticColors.StatusCompleted
    UserAnimeList.POSTPONED -> YummySemanticColors.StatusPostponed
    UserAnimeList.DROPPED -> YummySemanticColors.StatusDropped
}

private fun formatGrouped(value: Int): String = value.toString().reversed().chunked(3).joinToString(" ").reversed()
