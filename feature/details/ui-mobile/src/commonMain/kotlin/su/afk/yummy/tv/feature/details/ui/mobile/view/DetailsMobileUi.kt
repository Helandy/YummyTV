package su.afk.yummy.tv.feature.details.ui.mobile.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.feature.details.ui.mobile.utils.trimBelowLastBaseline

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DetailsMediaCard(
    title: String,
    subtitle: String?,
    imageModel: Any?,
    modifier: Modifier = Modifier,
    subtitleColor: Color = Color.Unspecified,
    footerText: String? = null,
    footerTextColor: Color = Color.Unspecified,
    secondaryFooterText: String? = null,
    secondaryFooterTextColor: Color = Color.Unspecified,
    badge: String? = null,
    /** Крупный блеклый текст под картинкой: виден, пока превью грузится или его нет. */
    placeholderText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    mediaWeight: Float = 0.42f,
    mediaAspectRatio: Float = 1.45f,
    mediaProgress: Float? = null,
    mediaProgressColor: Color = Color.Unspecified,
    mediaTopEndContent: (@Composable () -> Unit)? = null,
    /** Прижать подзаголовок и подписи к нижнему краю превью, заголовок остаётся сверху. */
    subtitleAtBottom: Boolean = false,
    /** Блок под основной строкой карточки — например, раскрывашка описания. */
    bottomContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    /** Долгое нажатие по карточке — например, меню действий над серией. */
    onLongClick: (() -> Unit)? = null,
) {
    val contentWeight = 1f - mediaWeight
    val hasBottomTexts =
        !subtitle.isNullOrBlank() || !footerText.isNullOrBlank() || !secondaryFooterText.isNullOrBlank()
    val resolvedMediaProgressColor = if (mediaProgressColor == Color.Unspecified) {
        MaterialTheme.colorScheme.primary
    } else {
        mediaProgressColor
    }
    val resolvedSubtitleColor = if (subtitleColor == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    } else {
        subtitleColor
    }
    val resolvedFooterTextColor = if (footerTextColor == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
    } else {
        footerTextColor
    }
    val resolvedSecondaryFooterTextColor = if (secondaryFooterTextColor == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
    } else {
        secondaryFooterTextColor
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (subtitleAtBottom) Modifier.height(IntrinsicSize.Min) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(mediaWeight)
                    .aspectRatio(mediaAspectRatio)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (!placeholderText.isNullOrBlank()) {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White.copy(alpha = 0.15f),
                    )
                }
                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (leadingIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                if (!badge.isNullOrBlank()) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                mediaTopEndContent?.let { content ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        content()
                    }
                }
                mediaProgress?.let { progress ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(resolvedMediaProgressColor.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(3.dp)
                                .background(resolvedMediaProgressColor),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .weight(contentWeight)
                    .then(if (subtitleAtBottom) Modifier.fillMaxHeight() else Modifier)
                    // Внизу базовая линия текста приподнята на высоту полосы прогресса у края превью.
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = if (subtitleAtBottom) 3.dp else 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(if (subtitleAtBottom) Modifier.fillMaxHeight() else Modifier),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitleAtBottom) Spacer(modifier = Modifier.weight(1f))
                    // Пустая колонка дала бы лишний зазор spacedBy под заголовком.
                    if (hasBottomTexts) {
                        Column(
                            modifier = if (subtitleAtBottom) Modifier.trimBelowLastBaseline() else Modifier,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    // Внизу — тот же стиль, что у времени серии на ТВ.
                                    style = if (subtitleAtBottom) {
                                        MaterialTheme.typography.labelSmall
                                    } else {
                                        MaterialTheme.typography.bodySmall
                                    },
                                    color = resolvedSubtitleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!footerText.isNullOrBlank()) {
                                Text(
                                    text = footerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = resolvedFooterTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!secondaryFooterText.isNullOrBlank()) {
                                Text(
                                    text = secondaryFooterText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = resolvedSecondaryFooterTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                trailingAction?.invoke()
            }
        }
        // Card — это Column, поэтому блок ложится под основной строкой карточки.
        bottomContent?.invoke()
    }
}

internal val DetailsPlayIcon: ImageVector = Icons.Filled.PlayArrow
