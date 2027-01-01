package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.anime.AnimeRating
import su.afk.yummy.tv.core.utils.formatting.formatRating
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_kinopoisk_rating
import su.afk.yummy.tv.feature.details.resources.details_mal_rating
import su.afk.yummy.tv.feature.details.resources.details_shikimori_rating_short
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ExternalRatingLabel
import kotlin.math.roundToInt
@Composable
internal fun HeroRatingRow(
    rating: AnimeRating,
    kinopoiskUrl: String? = null,
    shikimoriUrl: String? = null,
    myAnimeListUrl: String? = null,
    onExternalRatingClick: ((label: String, url: String) -> Unit)? = null,
) {
    val yaniRating = rating.average
    val ratings = buildList {
        rating.kinopoisk?.let {
            add(
                ExternalRatingLabel(
                    label = stringResource(Res.string.details_kinopoisk_rating, it.formatRating()),
                    rating = it,
                    url = kinopoiskUrl,
                ),
            )
        }
        rating.shikimori?.let {
            add(
                ExternalRatingLabel(
                    label = stringResource(Res.string.details_shikimori_rating_short, it.formatRating()),
                    rating = it,
                    url = shikimoriUrl,
                ),
            )
        }
        rating.myAnimeList?.let {
            add(
                ExternalRatingLabel(
                    label = stringResource(Res.string.details_mal_rating, it.formatRating()),
                    rating = it,
                    url = myAnimeListUrl,
                ),
            )
        }
    }
    if (yaniRating == null && ratings.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // Измеряем все подписи без переноса и уменьшаем строку целиком до ширины постера.
                val row = measurable.measure(Constraints())
                val width = constraints.maxWidth
                val scale = (width.toFloat() / row.width.coerceAtLeast(1)).coerceAtMost(1f)
                val height = constraints.constrainHeight((row.height * scale).roundToInt())
                layout(width, height) {
                    row.placeWithLayer((width - row.width) / 2, (height - row.height) / 2) {
                        scaleX = scale
                        scaleY = scale
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        yaniRating?.let { YaniRatingLabel(it) }
        ratings.forEach { item ->
            val clickHandler = if (onExternalRatingClick != null && item.url != null) {
                { onExternalRatingClick(item.label, item.url) }
            } else {
                null
            }
            RatingLabel(rating = item, onClick = clickHandler)
        }
    }
}
