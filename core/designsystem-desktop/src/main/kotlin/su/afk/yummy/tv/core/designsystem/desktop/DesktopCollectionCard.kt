package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors

private const val COLLAGE_STRIP_COUNT = 3
private const val COLLAGE_ASPECT_RATIO = 2.35f
private val CollageSlant = 28.dp
private val CollageGap = 4.dp

/**
 * Карточка коллекции для Desktop в визуальном стиле TV (`collections.webp`):
 * коллаж из трёх постеров с диагональными срезами, плашки просмотров/лайков поверх,
 * название снизу и акцентное кольцо 2dp при наведении.
 */
@Composable
fun DesktopCollectionCard(
    title: String,
    posterUrls: List<String>,
    likesCount: Int,
    viewsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.02f else 1f,
        animationSpec = tween(durationMillis = 150),
    )
    val borderColor by animateColorAsState(
        targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.medium)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (hovered) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shadowElevation = if (hovered) 10.dp else 0.dp,
        border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(COLLAGE_ASPECT_RATIO)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val stripWidth = (maxWidth + CollageSlant * 2 - CollageGap * 2) / COLLAGE_STRIP_COUNT
                val pitch = stripWidth - CollageSlant + CollageGap

                repeat(COLLAGE_STRIP_COUNT) { index ->
                    val url = posterUrls.getOrNull(index) ?: return@repeat
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset(x = pitch * index)
                            .width(stripWidth)
                            .fillMaxHeight()
                            .clip(
                                DesktopSlantedStripShape(
                                    slant = CollageSlant,
                                    flatLeft = index == 0,
                                    flatRight = index == COLLAGE_STRIP_COUNT - 1,
                                ),
                            ),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.2f),
                                0.5f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.42f),
                            ),
                        ),
                )

                if (viewsCount > 0 || likesCount > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (viewsCount > 0) {
                            CollectionStatPill(
                                icon = DesktopIcons.Views,
                                value = viewsCount,
                                tint = Color.White,
                            )
                        }
                        if (likesCount > 0) {
                            CollectionStatPill(
                                icon = DesktopIcons.Like,
                                value = likesCount,
                                tint = YummySemanticColors.InProgress,
                            )
                        }
                    }
                }
            }

            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CollectionStatPill(
    icon: ImageVector,
    value: Int,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = formatGroupedCount(value),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
    }
}

private fun formatGroupedCount(value: Int): String = value.toString().reversed().chunked(3).joinToString(" ").reversed()

private class DesktopSlantedStripShape(
    private val slant: Dp,
    private val flatLeft: Boolean = false,
    private val flatRight: Boolean = false,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val shift = with(density) { slant.toPx() }
        val path = Path().apply {
            moveTo(if (flatLeft) 0f else shift, 0f)
            lineTo(size.width, 0f)
            lineTo(if (flatRight) size.width else size.width - shift, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}
