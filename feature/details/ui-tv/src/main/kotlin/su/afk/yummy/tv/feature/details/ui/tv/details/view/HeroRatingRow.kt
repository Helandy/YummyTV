package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import su.afk.yummy.tv.core.model.anime.AnimeRating
import su.afk.yummy.tv.core.utils.formatting.formatRating
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ExternalRatingLabel
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_kinopoisk_rating
import su.afk.yummy.tv.feature.details.resources.details_mal_rating
import su.afk.yummy.tv.feature.details.resources.details_shikimori_rating_short
@Composable
internal fun HeroRatingRow(rating: AnimeRating) {
    val yaniRating = rating.average
    val ratings = buildList {
        rating.kinopoisk?.let {
            add(ExternalRatingLabel(stringResource(Res.string.details_kinopoisk_rating, it.formatRating()), it))
        }
        rating.shikimori?.let {
            add(ExternalRatingLabel(stringResource(Res.string.details_shikimori_rating_short, it.formatRating()), it))
        }
        rating.myAnimeList?.let {
            add(ExternalRatingLabel(stringResource(Res.string.details_mal_rating, it.formatRating()), it))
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
        ratings.forEach { RatingLabel(it) }
    }
}
