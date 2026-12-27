package su.afk.yummy.tv.feature.home.ui.desktop.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCircleIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import java.util.Locale

private const val HERO_AUTO_ADVANCE_MS = 7_500L

/**
 * Кинематографичный Hero-баннер для Главной Desktop (паритет с TV `home.webp`):
 * крупный арт справа с бесшовным горизонтальным градиентом в цвет поверхности,
 * тёмно-зелёный бейдж рейтинга ★, выразительный заголовок, описание,
 * акцентная hover-рамка 2dp и появляющиеся при наведении стрелки переключения.
 */
@Composable
internal fun DesktopHeroBanner(
    items: List<HomeFeedItem>,
    onOpen: (HomeFeedItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    var currentIndex by remember(items.size) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, items.lastIndex)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    LaunchedEffect(items.size, hovered, safeIndex) {
        if (items.size <= 1 || hovered) return@LaunchedEffect
        delay(HERO_AUTO_ADVANCE_MS)
        currentIndex = (safeIndex + 1) % items.size
    }

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val active = items[safeIndex]
    val borderColor by animateColorAsState(
        targetValue = if (hovered) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        },
        animationSpec = tween(durationMillis = 160),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(352.dp)
            .hoverable(interactionSource)
            .testTag("hero_${active.id}"),
        shape = MaterialTheme.shapes.large,
        color = surfaceColor,
        border = BorderStroke(if (hovered) 2.dp else 1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { onOpen(active) },
        ) {
            Crossfade(
                targetState = active,
                animationSpec = tween(durationMillis = 360),
                modifier = Modifier.fillMaxSize(),
            ) { item ->
                val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .fillMaxHeight()
                            .align(Alignment.CenterEnd)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        AsyncImage(
                            model = posterUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to surfaceColor,
                                        0.16f to surfaceColor.copy(alpha = 0.94f),
                                        0.48f to surfaceColor.copy(alpha = 0.35f),
                                        1.0f to Color.Transparent,
                                    ),
                                ),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.62f)
                            .padding(horizontal = 36.dp, vertical = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item.rating?.takeIf { it > 0.0 }?.let { rating ->
                                val starColor = when {
                                    rating >= 8.0 -> YummySemanticColors.ScoreHigh
                                    rating >= 5.0 -> YummySemanticColors.ScoreMid
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = starColor.copy(alpha = 0.18f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "★",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = starColor,
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", rating),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = starColor,
                                        )
                                    }
                                }
                            }
                            item.year?.takeIf { it > 0 }?.let { year ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                                ) {
                                    Text(
                                        text = year.toString(),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        DesktopPrimaryPill(
                            text = stringResource(Res.string.desktop_details),
                            icon = DesktopIcons.PlayFilled,
                            onClick = { onOpen(item) },
                            height = 42.dp,
                        )
                    }
                }
            }

            if (items.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 36.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.indices.forEach { idx ->
                        val isSelected = idx == safeIndex
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 22.dp else 7.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    },
                                )
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { currentIndex = idx },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hovered,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DesktopCircleIconButton(
                            icon = DesktopIcons.ChevronLeft,
                            contentDescription = "",
                            onClick = { currentIndex = if (safeIndex > 0) safeIndex - 1 else items.lastIndex },
                            containerColor = Color.Black.copy(alpha = 0.62f),
                            size = 38.dp,
                        )
                        DesktopCircleIconButton(
                            icon = DesktopIcons.ChevronRight,
                            contentDescription = "",
                            onClick = { currentIndex = (safeIndex + 1) % items.size },
                            containerColor = Color.Black.copy(alpha = 0.62f),
                            size = 38.dp,
                        )
                    }
                }
            }
        }
    }
}
