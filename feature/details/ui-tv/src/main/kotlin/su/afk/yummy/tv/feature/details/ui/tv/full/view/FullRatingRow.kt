package su.afk.yummy.tv.feature.details.ui.tv.full.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.utils.kinopoiskUrl
import su.afk.yummy.tv.core.model.anime.utils.myAnimeListUrl
import su.afk.yummy.tv.core.model.anime.utils.shikimoriUrl
import su.afk.yummy.tv.core.utils.formatting.formatRating
import su.afk.yummy.tv.core.utils.formatting.toGroupedCount
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_full_rating_votes
import su.afk.yummy.tv.feature.details.resources.details_full_views
import su.afk.yummy.tv.feature.details.resources.details_kinopoisk_rating
import su.afk.yummy.tv.feature.details.resources.details_mal_rating
import su.afk.yummy.tv.feature.details.resources.details_shikimori_rating
import su.afk.yummy.tv.feature.details.ui.tv.utils.formatViews

@Composable
internal fun FullRatingRow(details: AnimeDetails) {
    val ratings = buildList {
        details.views?.let { add(stringResource(Res.string.details_full_views, it.formatViews())) }
        details.rating.counters?.let { add(stringResource(Res.string.details_full_rating_votes, it.toGroupedCount())) }
        if (details.myAnimeListUrl() == null) {
            details.rating.myAnimeList?.let {
                add(
                    stringResource(
                        Res.string.details_mal_rating,
                        it.formatRating(),
                    ),
                )
            }
        }
        if (details.kinopoiskUrl() == null) {
            details.rating.kinopoisk?.let {
                add(
                    stringResource(
                        Res.string.details_kinopoisk_rating,
                        it.formatRating(),
                    ),
                )
            }
        }
        if (details.shikimoriUrl() == null) {
            details.rating.shikimori?.let {
                add(
                    stringResource(
                        Res.string.details_shikimori_rating,
                        it.formatRating(),
                    ),
                )
            }
        }
    }
    if (details.rating.average == null && ratings.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        details.rating.average?.let { rating ->
            FullYaniRatingLabel(rating)
        }
        ratings.forEach { rating ->
            Text(
                text = rating,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f),
            )
        }
    }
}
