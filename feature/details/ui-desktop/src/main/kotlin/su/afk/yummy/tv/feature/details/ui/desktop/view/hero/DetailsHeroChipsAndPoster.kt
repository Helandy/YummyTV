package su.afk.yummy.tv.feature.details.ui.desktop.view.hero

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.utils.kinopoiskUrl
import su.afk.yummy.tv.core.model.anime.utils.myAnimeListUrl
import su.afk.yummy.tv.core.model.anime.utils.shikimoriUrl
import su.afk.yummy.tv.feature.details.details.DetailsState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroChipsRow(
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val genres = details.genres.filter { it.title.isNotBlank() }
    val studios = details.studios.filter { it.title.isNotBlank() }
    val creators = details.creators.filter { it.title.isNotBlank() }
    if (genres.isEmpty() && studios.isEmpty() && creators.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        genres.forEach { genre ->
            val id = genre.id
            HeroChip(
                text = genre.title,
                onClick = id?.let { { onEvent(DetailsState.Event.GenreSelected(it)) } },
                modifier = if (id != null) Modifier.testTag("title_genre_$id") else Modifier,
            )
        }
        studios.forEach { studio ->
            val id = studio.id
            HeroChip(
                text = studio.title,
                accented = true,
                onClick = id?.let { { onEvent(DetailsState.Event.StudioSelected(it, studio.url)) } },
                modifier = if (id != null) Modifier.testTag("title_studio_$id") else Modifier,
            )
        }
        creators.take(3).forEach { creator ->
            val id = creator.id
            HeroChip(
                text = creator.title,
                onClick = id?.let { { onEvent(DetailsState.Event.DirectorSelected(it)) } },
                modifier = if (id != null) Modifier.testTag("title_creator_$id") else Modifier,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroPosterColumn(
    details: AnimeDetails?,
    displayTitle: String,
    displayPoster: String?,
    wide: Boolean,
    onPosterClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(if (wide) 292.dp else 220.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val posterShape = RoundedCornerShape(20.dp)
        val posterGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .shadow(
                    elevation = 22.dp,
                    shape = posterShape,
                    ambientColor = posterGlow,
                    spotColor = posterGlow,
                )
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), posterShape)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(enabled = details?.poster != null, onClick = onPosterClick),
        ) {
            AsyncImage(
                model = displayPoster,
                contentDescription = displayTitle,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }

        details?.rating?.let { rating ->
            val uriHandler = LocalUriHandler.current
            val hasAny = listOfNotNull(
                rating.average?.takeIf { it > 0.0 },
                rating.kinopoisk?.takeIf { it > 0.0 },
                rating.shikimori?.takeIf { it > 0.0 },
                rating.myAnimeList?.takeIf { it > 0.0 },
            ).isNotEmpty()
            if (hasAny) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    rating.average?.takeIf { it > 0.0 }?.let { score ->
                        Text(
                            text = "★ ${String.format(Locale.US, "%.1f", score)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor(score),
                        )
                    }
                    rating.kinopoisk?.takeIf { it > 0.0 }?.let { score ->
                        ExternalScoreText(
                            label = "КП",
                            score = score,
                            onClick = details.kinopoiskUrl()?.let { url ->
                                { runCatching { uriHandler.openUri(url) } }
                            },
                        )
                    }
                    rating.shikimori?.takeIf { it > 0.0 }?.let { score ->
                        ExternalScoreText(
                            label = "Shiki",
                            score = score,
                            onClick = details.shikimoriUrl()?.let { url ->
                                { runCatching { uriHandler.openUri(url) } }
                            },
                        )
                    }
                    rating.myAnimeList?.takeIf { it > 0.0 }?.let { score ->
                        ExternalScoreText(
                            label = "MAL",
                            score = score,
                            onClick = details.myAnimeListUrl()?.let { url ->
                                { runCatching { uriHandler.openUri(url) } }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroChip(
    text: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    accented: Boolean = false,
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = CircleShape,
        color = if (accented) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            1.dp,
            if (accented) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            },
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (accented) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ExternalScoreText(
    label: String,
    score: Double,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text = "$label ${String.format(Locale.US, "%.1f", score)}",
        modifier = if (onClick != null) {
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        } else {
            Modifier
        },
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = scoreColor(score),
    )
}

@Composable
private fun scoreColor(score: Double): Color = when {
    score >= 8.0 -> YummySemanticColors.ScoreHigh
    score >= 5.0 -> YummySemanticColors.ScoreMid
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
