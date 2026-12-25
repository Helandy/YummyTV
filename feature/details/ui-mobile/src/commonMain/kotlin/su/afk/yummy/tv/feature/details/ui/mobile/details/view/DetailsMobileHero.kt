package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_back
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.designsystem.components.UserRatingChip
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.formatAiredProgress
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.formatNextEpisodeRelease
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.resources.details_new_search
import su.afk.yummy.tv.feature.details.resources.details_share
@Composable
internal fun DetailsMobileHero(
    state: DetailsState.State,
    details: AnimeDetails,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onNewSearch: () -> Unit,
    onPosterClick: () -> Unit,
    onInfoClick: () -> Unit,
    onWatchSelected: () -> Unit,
    onWatchLongClick: (String) -> Unit,
    onLibraryToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    /** Высота плашки поверх шапки: контент сдвигается вниз, фон остаётся под статус-баром. */
    topExtra: Dp = 0.dp,
) {
    val screenWidthDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val posterWidth = (screenWidthDp * 0.46f).coerceIn(150.dp, 210.dp)
    val posterUrls = details.poster.posterUrls()
    // Сверху шапки лежат иконки цвета onSurface: на светлой теме вуаль светлая, иначе они сливаются с чёрным.
    val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val heroTopScrim = if (lightBackground) MaterialTheme.colorScheme.background else Color.Black

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        FallbackAsyncImage(
            models = posterUrls,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .blur(28.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to heroTopScrim.copy(alpha = if (lightBackground) 0.60f else 0.30f),
                            0.36f to heroTopScrim.copy(alpha = if (lightBackground) 0.40f else 0.18f),
                            0.54f to MaterialTheme.colorScheme.surface.copy(alpha = 0.26f),
                            0.76f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            1f to MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = topExtra)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val canShare = details.animeUrl.isNotBlank()
            state.userRating?.let { userRating ->
                UserRatingChip(
                    rating = userRating,
                    textStyle = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            IconButton(
                onClick = onNewSearch,
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(DetailsRes.string.details_new_search),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                )
            }
            if (canShare) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(DetailsRes.string.details_share),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                    )
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = topExtra)
                .padding(start = 12.dp)
                .size(52.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(DesignSystemRes.string.common_back),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = topExtra)
                .padding(horizontal = 16.dp)
                .padding(top = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val posterShape = RoundedCornerShape(16.dp)
            FallbackAsyncImage(
                models = posterUrls,
                contentDescription = details.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(posterWidth)
                    .aspectRatio(2f / 3f)
                    .shadow(16.dp, posterShape)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), posterShape)
                    .clip(posterShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onPosterClick),
            )
            DetailsRatingRow(
                details = details,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = details.title,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val originalTitle = details.otherTitles.firstOrNull { it.isNotBlank() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                originalTitle?.let {
                    Text(
                        text = it,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(DetailsRes.string.details_full_details),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onInfoClick),
                )
            }
            DetailsMetaChips(details)
            details.episodes?.formatNextEpisodeRelease()?.let { nextEpisode ->
                Text(
                    text = nextEpisode,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
            }
            details.episodes?.formatAiredProgress(details.status)?.let { progress ->
                Text(
                    text = progress,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )
            }
            DetailsPrimaryActions(
                state = state,
                details = details,
                onWatchSelected = onWatchSelected,
                onWatchLongClick = onWatchLongClick,
                onLibraryToggle = onLibraryToggle,
                onFavoriteToggle = onFavoriteToggle,
                // Нижний зазор до «Серии/Подписки» — только 24dp общего spacedBy списка (было 12+24=36dp).
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
