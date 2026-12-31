package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order_current
import su.afk.yummy.tv.core.model.anime.AnimeViewingOrderItem
import su.afk.yummy.tv.feature.details.resources.details_mobile_universe_show_all
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

/**
 * TV-лента «Хронология франшизы» (`viewing-order.webp` / `DetailsUniverseRow`):
 * линия времени с годами, номерами узлов и маркером «ВЫ ЗДЕСЬ» прямо над постерами.
 */
@Composable
internal fun DetailsUniverseRow(
    items: List<AnimeViewingOrderItem>,
    currentAnimeId: Int,
    onAnimeClick: (Int) -> Unit,
    onShowAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.size <= 1) return
    val cardWidth = (LocalDesktopCardSize.current + 12).coerceAtLeast(168).dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DesktopSectionHeader(
            title = stringResource(Res.string.desktop_viewing_order),
            action = {
                TextButton(
                    onClick = onShowAllClick,
                    modifier = Modifier.testTag("title_viewing_order"),
                ) {
                    Text(
                        text = stringResource(DetailsRes.string.details_mobile_universe_show_all),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )

        DesktopHorizontalCarousel(horizontalSpacing = 14.dp) {
            itemsIndexed(items, key = { index, item -> "vo_${item.animeId}_$index" }) { index, item ->
                val isCurrent = item.animeId == currentAnimeId
                val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                Column(
                    modifier = Modifier.width(cardWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isCurrent) {
                            stringResource(Res.string.desktop_viewing_order_current).uppercase()
                        } else {
                            item.year?.toString().orEmpty().ifBlank { " " }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(
                                    when {
                                        index == 0 -> Color.Transparent
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 28.dp else 24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(
                                    if (index == items.lastIndex) {
                                        Color.Transparent
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                    }

                    DesktopPosterCard(
                        title = item.title,
                        posterUrl = posterUrl,
                        year = "",
                        rating = item.rating,
                        type = item.type,
                        subtitle = item.relation,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        onClick = { onAnimeClick(item.animeId) },
                    )
                }
            }
        }
    }
}
