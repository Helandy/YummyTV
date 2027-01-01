package su.afk.yummy.tv.feature.details.ui.tv.full.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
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
import su.afk.yummy.tv.feature.details.ui.tv.full.model.ExternalRatingLink

internal fun AnimeDetails.hasExternalRatingLinks(): Boolean =
    (rating.kinopoisk != null && kinopoiskUrl() != null) ||
        (rating.shikimori != null && shikimoriUrl() != null) ||
        (rating.myAnimeList != null && myAnimeListUrl() != null)

@Composable
internal fun FullExternalRatingsRow(details: AnimeDetails) {
    val openUrl = rememberPlatformOpenUrl()
    val links = buildList {
        details.rating.kinopoisk?.let { score ->
            details.kinopoiskUrl()?.let { url ->
                add(
                    ExternalRatingLink(
                        label = stringResource(Res.string.details_kinopoisk_rating, score.formatRating()),
                        url = url,
                    ),
                )
            }
        }
        details.rating.shikimori?.let { score ->
            details.shikimoriUrl()?.let { url ->
                add(
                    ExternalRatingLink(
                        label = stringResource(Res.string.details_shikimori_rating, score.formatRating()),
                        url = url,
                    ),
                )
            }
        }
        details.rating.myAnimeList?.let { score ->
            details.myAnimeListUrl()?.let { url ->
                add(
                    ExternalRatingLink(
                        label = stringResource(Res.string.details_mal_rating, score.formatRating()),
                        url = url,
                    ),
                )
            }
        }
    }
    if (links.isEmpty()) return

    var selectedLink by remember { mutableStateOf<ExternalRatingLink?>(null) }

    FullDetailsRow(label = stringResource(Res.string.details_rating_button)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            links.forEach { link ->
                FullDetailsChip(
                    label = link.label,
                    onClick = { selectedLink = link },
                )
            }
        }
    }

    selectedLink?.let { link ->
        val url = link.url ?: return@let
        ExternalRatingLinkDialog(
            title = link.label,
            url = url,
            onOpenInBrowser = { openUrl(url) },
            onDismiss = { selectedLink = null },
        )
    }
}
