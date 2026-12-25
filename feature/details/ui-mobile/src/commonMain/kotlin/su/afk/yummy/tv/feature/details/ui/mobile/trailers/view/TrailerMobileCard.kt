package su.afk.yummy.tv.feature.details.ui.mobile.trailers.view

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.feature.details.ui.mobile.view.DetailsMediaCard
import su.afk.yummy.tv.feature.details.ui.mobile.view.DetailsPlayIcon
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_trailer_number
@Composable
internal fun TrailerMobileCard(
    number: Int,
    trailer: AnimeTrailer,
    onClick: () -> Unit,
) {
    DetailsMediaCard(
        title = stringResource(Res.string.details_trailer_number, number),
        subtitle = trailer.youtubeWatchUrl ?: trailer.iframeUrl,
        imageModel = trailer.youtubeThumbnailUrl,
        leadingIcon = DetailsPlayIcon,
        mediaWeight = 0.56f,
        onClick = onClick,
    )
}
