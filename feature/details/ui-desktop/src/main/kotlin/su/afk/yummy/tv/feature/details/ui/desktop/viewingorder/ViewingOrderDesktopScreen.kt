package su.afk.yummy.tv.feature.details.ui.desktop.viewingorder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order_current
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order_empty
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderState

/**
 * Хронология франшизы в стиле TV (`viewing-order.webp`):
 * горизонтальная линия времени с годами, пронумерованными узлами, маркером текущего тайтла
 * и карточками с постерами, рейтингом, типом и подписью связи.
 */
@Composable
fun ViewingOrderDesktopScreen(
    state: ViewingOrderState.State,
    effect: Flow<ViewingOrderState.Effect>,
    onEvent: (ViewingOrderState.Event) -> Unit,
) {
    val cardWidth = (LocalDesktopCardSize.current + 24).coerceAtLeast(184).dp

    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.items.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(ViewingOrderState.Event.RetrySelected) },
        retryTag = "viewingOrderRetry",
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.desktop_viewing_order_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(ViewingOrderState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("viewingOrderBack"),
                )
                Text(
                    text = stringResource(Res.string.desktop_viewing_order),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart,
        ) {
            DesktopHorizontalCarousel(
                modifier = Modifier.testTag("viewingOrderList"),
                horizontalSpacing = 18.dp,
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                itemsIndexed(state.items, key = { index, item -> "${item.animeId}:$index" }) { index, item ->
                    val isCurrent = item.animeId == state.currentAnimeId
                    val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                    Column(
                        modifier = Modifier.width(cardWidth),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Год или маркер «ВЫ ЗДЕСЬ»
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

                        // Узел линии времени с порядковым номером
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp)
                                    .background(
                                        if (index == 0) {
                                            MaterialTheme.colorScheme.background
                                        } else if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        },
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 30.dp else 26.dp)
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
                                    style = MaterialTheme.typography.labelMedium,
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
                                        if (index == state.items.lastIndex) {
                                            MaterialTheme.colorScheme.background
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        },
                                    ),
                            )
                        }

                        // Постер-карточка
                        DesktopPosterCard(
                            title = item.title,
                            posterUrl = posterUrl,
                            year = "",
                            rating = item.rating,
                            type = item.type,
                            subtitle = item.relation,
                            subtitleColor = MaterialTheme.colorScheme.primary,
                            onClick = { onEvent(ViewingOrderState.Event.AnimeSelected(item.animeId)) },
                            modifier = Modifier.testTag("viewingOrder_$index"),
                        )
                    }
                }
            }
        }
    }
}
