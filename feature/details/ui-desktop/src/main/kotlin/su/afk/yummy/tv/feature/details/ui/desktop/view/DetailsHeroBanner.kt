package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.feature.details.details.DetailsState
import java.util.Locale

/**
 * Кинематографичная шапка экрана деталей тайтла (паритет с TV `DetailsBody`):
 * фоновый арт справа с плавным градиентом, постер с тенью, мета-бейджи, жанры и кнопка просмотра.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroBanner(
    details: AnimeDetails?,
    displayTitle: String,
    displayPoster: String?,
    backdropUrl: String?,
    split: Boolean,
    wide: Boolean,
    onEvent: (DetailsState.Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = surfaceColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val artUrl = backdropUrl?.takeIf { it.isNotBlank() } ?: displayPoster
            if (!artUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .align(Alignment.CenterEnd),
                ) {
                    AsyncImage(
                        model = artUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        alpha = 0.28f,
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .fillMaxHeight()
                            .align(Alignment.CenterEnd),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to surfaceColor,
                                    0.38f to surfaceColor,
                                    0.72f to surfaceColor.copy(alpha = 0.65f),
                                    1.0f to Color.Transparent,
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    1.0f to surfaceColor.copy(alpha = 0.92f),
                                ),
                            ),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    AsyncImage(
                        model = displayPoster,
                        contentDescription = displayTitle,
                        modifier = Modifier
                            .width(if (split) 160.dp else if (wide) 208.dp else 140.dp)
                            .aspectRatio(0.68f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable(enabled = details?.poster != null) {
                                onEvent(DetailsState.Event.PosterClicked)
                            },
                        contentScale = ContentScale.Crop,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        details?.rating?.average?.takeIf { it > 0.0 }?.let { score ->
                            val bg = when {
                                score >= 8.0 -> YummySemanticColors.ScoreHigh
                                score >= 5.0 -> YummySemanticColors.ScoreMid
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            MetaBadge(
                                text = "★ ${String.format(Locale.US, "%.1f", score)}",
                                containerColor = bg,
                                contentColor = YummySemanticColors.OnScoreBadge,
                            )
                        }
                        details?.year?.takeIf { it > 0 }?.let { MetaBadge(it.toString()) }
                        details?.type?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                        details?.status?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                        details?.episodes?.let { ep ->
                            val label = listOfNotNull(ep.aired, ep.count).joinToString(" / ")
                            if (label.isNotBlank()) {
                                MetaBadge("${stringResource(Res.string.desktop_episodes)}: $label")
                            }
                        }
                    }

                    val genres = details?.genres.orEmpty().map { it.title }.filter { it.isNotBlank() }.take(6)
                    if (genres.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            genres.forEach { genre ->
                                MetaBadge(
                                    text = genre,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (details != null) {
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = { onEvent(DetailsState.Event.WatchSelected) },
                            modifier = Modifier.testTag("detailsHeroWatch"),
                        ) {
                            Text(stringResource(Res.string.desktop_play))
                        }
                    }
                }
            }
        }
    }
}
