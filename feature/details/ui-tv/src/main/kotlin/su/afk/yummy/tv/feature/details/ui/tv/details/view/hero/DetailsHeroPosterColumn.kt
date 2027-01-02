package su.afk.yummy.tv.feature.details.ui.tv.details.view.hero

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.model.anime.utils.kinopoiskUrl
import su.afk.yummy.tv.core.model.anime.utils.myAnimeListUrl
import su.afk.yummy.tv.core.model.anime.utils.shikimoriUrl
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.localTopOf
import su.afk.yummy.tv.feature.details.ui.tv.details.view.HeroRatingRow
import su.afk.yummy.tv.feature.details.ui.tv.full.view.ExternalRatingLinkDialog

private val HERO_POSTER_CORNER = 20.dp
private val HERO_POSTER_ELEVATION = 24.dp

@Composable
internal fun DetailsHeroPosterColumn(
    details: AnimeDetails,
    posterWidth: Dp,
    posterAlpha: Float,
    heroCoordinatesProvider: () -> LayoutCoordinates?,
    onPosterBottomChanged: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(posterWidth)
            .onGloballyPositioned { coordinates ->
                heroCoordinatesProvider()?.let {
                    onPosterBottomChanged(it.localTopOf(coordinates) + coordinates.size.height)
                }
            }
            .graphicsLayer { alpha = posterAlpha },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val posterShape = RoundedCornerShape(HERO_POSTER_CORNER)
        val posterGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .shadow(
                    elevation = HERO_POSTER_ELEVATION,
                    shape = posterShape,
                    ambientColor = posterGlow,
                    spotColor = posterGlow,
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    posterShape,
                ),
            shape = posterShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            FallbackAsyncImage(
                models = details.poster.posterUrls(),
                contentDescription = details.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val openUrl = rememberPlatformOpenUrl()
        var selectedRatingLink by remember { mutableStateOf<Pair<String, String>?>(null) }
        HeroRatingRow(
            rating = details.rating,
            kinopoiskUrl = details.kinopoiskUrl(),
            shikimoriUrl = details.shikimoriUrl(),
            myAnimeListUrl = details.myAnimeListUrl(),
            onExternalRatingClick = { label, url -> selectedRatingLink = label to url },
        )
        selectedRatingLink?.let { (label, url) ->
            ExternalRatingLinkDialog(
                title = label,
                url = url,
                onOpenInBrowser = { openUrl(url) },
                onDismiss = { selectedRatingLink = null },
            )
        }
    }
}
