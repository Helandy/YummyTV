@file:JvmName("MobileContinueWatchingSectionKt")

package su.afk.yummy.tv.feature.home.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.MobileSectionHeader
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileProgressMediaCard
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailModels
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.home.ui.mobile.utils.episodeSubtitle
import su.afk.yummy.tv.feature.home.ui.mobile.utils.timingSubtitle
import su.afk.yummy.tv.feature.home.ui.mobile.utils.watchProgress
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.continue_watching
import su.afk.yummy.tv.feature.home.resources.home_episode
import su.afk.yummy.tv.feature.home.resources.home_episode_number
@Composable
internal fun ContinueWatchingSection(
    entries: List<HomeContinueWatchingItem>,
    launchingAnimeId: Int?,
    onEntrySelected: (HomeContinueWatchingItem) -> Unit,
    onEntryLongClick: (HomeContinueWatchingItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MobileSectionHeader(
            title = stringResource(Res.string.continue_watching),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(
                items = entries,
                key = { index, entry ->
                    "${entry.animeId}-${entry.episode}-${entry.videoId}-${entry.updatedAt}-$index"
                },
            ) { _, entry ->
                val episodeTitle = if (entry.episode.isBlank()) {
                    stringResource(Res.string.home_episode)
                } else {
                    stringResource(Res.string.home_episode_number, entry.episode)
                }
                val imageModels = episodeThumbnailModels(
        thumbnail = episodeThumbnailOf(entry.animeId, entry.episode, entry.screenshotUrl, entry.episodeUrl),
        posterUrls = entry.poster.posterUrls(),
    )
                MobileProgressMediaCard(
                    title = entry.animeTitle.ifBlank { episodeTitle },
                    imageModels = imageModels,
                    subtitle = entry.episodeSubtitle(),
                    subtitleColor = MaterialTheme.colorScheme.secondary,
                    trailingSubtitle = entry.timingSubtitle(),
                    progress = entry.watchProgress(),
                    isLoading = entry.animeId == launchingAnimeId,
                    placeholderText = entry.episode,
                    onLongClick = { onEntryLongClick(entry) },
                    onClick = { onEntrySelected(entry) },
                )
            }
        }
    }
}
