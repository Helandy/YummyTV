package su.afk.yummy.tv.feature.details.ui.desktop.view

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.details_mobile_blogger_videos_hint
import su.afk.yummy.tv.feature.details.resources.details_mobile_trailers_hint
import su.afk.yummy.tv.feature.details.resources.details_mobile_video_section
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

/**
 * TV-секция «Видео» (`DetailsVideoSection`):
 * 16:9 карточки «Трейлеры» (с превью YouTube и счётчиком) и «Видео блогеров».
 */
@Composable
internal fun DetailsVideoSection(
    trailers: List<AnimeTrailer>,
    posterUrl: String?,
    hasBloggerVideos: Boolean,
    onEvent: (DetailsState.Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DesktopSectionHeader(title = stringResource(DetailsRes.string.details_mobile_video_section))
        DesktopHorizontalCarousel {
            item(key = "trailers") {
                val thumbUrl = trailers.firstNotNullOfOrNull { it.youtubeThumbnailUrl } ?: posterUrl
                DetailsVideoThumbCard(
                    title = stringResource(DetailsRes.string.details_trailers),
                    subtitle = stringResource(DetailsRes.string.details_mobile_trailers_hint),
                    imageUrl = thumbUrl,
                    badge = trailers.size.takeIf { it > 0 }?.toString(),
                    icon = DesktopIcons.Video,
                    onClick = { onEvent(DetailsState.Event.TrailersSelected) },
                    modifier = Modifier.testTag("title_trailers"),
                )
            }
            if (hasBloggerVideos) {
                item(key = "blogger_videos") {
                    DetailsVideoThumbCard(
                        title = stringResource(Res.string.desktop_blogger_videos),
                        subtitle = stringResource(DetailsRes.string.details_mobile_blogger_videos_hint),
                        imageUrl = posterUrl,
                        badge = null,
                        icon = DesktopIcons.Player,
                        onClick = { onEvent(DetailsState.Event.BloggerVideosSelected) },
                        modifier = Modifier.testTag("title_blogger_videos"),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsVideoThumbCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    badge: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.022f else 1f,
        animationSpec = tween(150),
    )
    val borderColor by animateColorAsState(
        targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(150),
    )

    Surface(
        modifier = modifier
            .width(304.dp)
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
        border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.2f),
                            0.45f to Color.Black.copy(alpha = 0.35f),
                            1.0f to Color.Black.copy(alpha = 0.86f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (hovered) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.94f)
                        } else {
                            Color.Black.copy(alpha = 0.58f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = DesktopIcons.PlayFilled,
                    contentDescription = null,
                    tint = if (hovered) MaterialTheme.colorScheme.onPrimary else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (!badge.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = badge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
