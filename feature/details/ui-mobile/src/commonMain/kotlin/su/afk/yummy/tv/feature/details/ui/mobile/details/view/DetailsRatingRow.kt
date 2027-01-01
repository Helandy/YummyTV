package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.toRatingColor
import su.afk.yummy.tv.core.designsystem.components.toRatingTextColor
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.utils.kinopoiskUrl
import su.afk.yummy.tv.core.model.anime.utils.myAnimeListUrl
import su.afk.yummy.tv.core.model.anime.utils.shikimoriUrl
import su.afk.yummy.tv.core.utils.formatting.formatRating
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_kinopoisk_rating
import su.afk.yummy.tv.feature.details.resources.details_mal_rating
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_shikimori_rating
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.RatingLabel
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsRatingRow(
    details: AnimeDetails,
    modifier: Modifier = Modifier,
) {
    val openUrl = rememberPlatformOpenUrl()
    val average = details.rating.average
    val externalLabels = buildList {
        details.rating.kinopoisk?.let {
            add(
                RatingLabel(
                    label = stringResource(
                        Res.string.details_kinopoisk_rating,
                        it.formatRating(),
                    ),
                    isPrimary = false,
                    rating = it,
                    url = details.kinopoiskUrl(),
                ),
            )
        }
        details.rating.shikimori?.let {
            add(
                RatingLabel(
                    label = stringResource(
                        Res.string.details_shikimori_rating,
                        it.formatRating(),
                    ),
                    isPrimary = false,
                    rating = it,
                    url = details.shikimoriUrl(),
                ),
            )
        }
        details.rating.myAnimeList?.let {
            add(
                RatingLabel(
                    label = stringResource(
                        Res.string.details_mal_rating,
                        it.formatRating(),
                    ),
                    isPrimary = false,
                    rating = it,
                    url = details.myAnimeListUrl(),
                ),
            )
        }
    }
    if (average == null && externalLabels.isEmpty()) return

    var showExternalRatings by remember(externalLabels) { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DetailsAverageRating(
            rating = average,
            expandable = externalLabels.isNotEmpty(),
            onClick = { showExternalRatings = !showExternalRatings },
        )
        // Отступ над чипами живёт внутри анимируемого контента: spacedBy у Column добавлял его
        // скачком в начале раскрытия и убирал скачком в конце сворачивания.
        AnimatedVisibility(
            visible = showExternalRatings && externalLabels.isNotEmpty(),
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(260, delayMillis = 120), shrinkTowards = Alignment.Top),
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                externalLabels.forEach { item ->
                    DetailsRatingChip(
                        item = item,
                        onClick = item.url?.let { url -> { openUrl(url) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsAverageRating(
    rating: Double?,
    expandable: Boolean,
    onClick: () -> Unit,
) {
    val color = rating?.toRatingTextColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = expandable, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = color ?: Color(0xFFFF8A00),
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = rating?.formatRating() ?: stringResource(Res.string.details_rating_button),
            style = MaterialTheme.typography.titleLarge,
            color = color ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetailsRatingChip(
    item: RatingLabel,
    onClick: (() -> Unit)? = null,
) {
    val color = item.rating?.toRatingColor() ?: Color.White
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                color = Color.Black.copy(alpha = 0.46f),
                shape = shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = color.copy(alpha = 0.8f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}
