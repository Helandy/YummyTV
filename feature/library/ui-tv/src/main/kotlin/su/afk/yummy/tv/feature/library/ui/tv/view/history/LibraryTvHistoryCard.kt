package su.afk.yummy.tv.feature.library.ui.tv.view.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.locals.LocalNowMillis
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_episode_number
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryDetailsButton
import su.afk.yummy.tv.feature.library.utils.timingLabel
import su.afk.yummy.tv.feature.library.utils.watchedAtLabel

@Composable
internal fun LibraryTvHistoryCard(
    entry: WatchHistoryEntry,
    progress: AnimeWatchProgress?,
    cardFocusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onDetailsClick: () -> Unit,
) {
    val detailsFocusRequester = remember(entry.animeId, entry.episode) { FocusRequester() }
    Surface(
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocused() }
            .focusRequester(cardFocusRequester)
            .focusProperties { right = detailsFocusRequester }
            .tvFocusableClick(
                onClick = {
                    onFocused()
                    onClick()
                },
            ),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SubcomposeAsyncImage(
                // Серверный скриншот истории — подсказка: Tenrai и Kodik резолвер пробует сам.
                model = episodeThumbnailOf(
                    animeId = entry.animeId,
                    episode = entry.episode,
                    screenshotUrl = entry.screenshotUrl ?: progress?.screenshotUrl.orEmpty(),
                    episodeUrl = progress?.episodeUrl.orEmpty(),
                ),
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(160.dp)
                    .height(90.dp),
            ) {
                val state by painter.state.collectAsStateWithLifecycle()
                if (state is AsyncImagePainter.State.Success) {
                    SubcomposeAsyncImageContent()
                } else {
                    AsyncImage(
                        model = entry.posterUrl,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleLarge)
                if (entry.episode.isNotBlank()) {
                    Text(stringResource(Res.string.library_episode_number, entry.episode))
                }
                entry.timingLabel()?.let { Text(it) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        entry.watchedAtLabel(LocalNowMillis.current()).orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LibraryDetailsButton(
                        onClick = {
                            onFocused()
                            onDetailsClick()
                        },
                        modifier = Modifier
                            .focusRequester(detailsFocusRequester)
                            .focusProperties { left = cardFocusRequester },
                    )
                }
            }
        }
    }
}
