package su.afk.yummy.tv.feature.library.ui.mobile.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.locals.LocalNowMillis
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.common_sign_in
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_episode_number
import su.afk.yummy.tv.feature.library.resources.library_history_empty
import su.afk.yummy.tv.feature.library.resources.library_history_error
import su.afk.yummy.tv.feature.library.resources.library_history_sign_in
import su.afk.yummy.tv.feature.library.resources.library_mobile_details_content_description
import su.afk.yummy.tv.feature.library.utils.historyProgressKey
import su.afk.yummy.tv.feature.library.utils.timingLabel
import su.afk.yummy.tv.feature.library.utils.watchedAtLabel
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

@Composable
internal fun LibraryMobileHistoryPage(
    history: Flow<PagingData<WatchHistoryEntry>>,
    localProgress: ImmutableMap<String, AnimeWatchProgress>,
    isSignedIn: Boolean,
    onEntrySelected: (WatchHistoryEntry) -> Unit,
    onDetailsSelected: (WatchHistoryEntry) -> Unit,
    onSignInSelected: () -> Unit,
) {
    if (!isSignedIn) {
        MobileMessage(
            title = stringResource(Res.string.library_history_sign_in),
            icon = Icons.Filled.AccountCircle,
            actionLabel = stringResource(DesignSystemRes.string.common_sign_in),
            onAction = onSignInSelected,
        )
        return
    }
    val items = history.collectAsLazyPagingItems()
    val refreshState = items.loadState.refresh
    when {
        refreshState is LoadState.Loading -> HistoryMessage(null, loading = true)
        refreshState is LoadState.Error -> MobileMessage(
            title = stringResource(Res.string.library_history_error),
            description = refreshState.error.uiMessage(),
            icon = Icons.Filled.Warning,
            actionLabel = stringResource(DesignSystemRes.string.common_retry),
            onAction = items::retry,
        )
        items.itemCount == 0 -> HistoryMessage(stringResource(Res.string.library_history_empty))
        else -> LazyColumn(
            modifier = Modifier
                .mobileContentMaxWidth()
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = MobileBottomBarDefaults.contentBottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items.itemCount,
                key = { index ->
                    items.getOrNull(index)?.let {
                        lazyKey("history", "${it.animeId}_${it.episode}_${it.watchedAtSeconds}")
                    } ?: lazyKey("history", null, index)
                },
            ) { index ->
                items.getOrNull(index)?.let { entry ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEntrySelected(entry) },
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SubcomposeAsyncImage(
                                model = localProgress[entry.historyProgressKey].let { progress ->
                                    // Серверный скриншот истории — подсказка: Tenrai и Kodik резолвер пробует сам.
                                    episodeThumbnailOf(
                                        animeId = entry.animeId,
                                        episode = entry.episode,
                                        screenshotUrl = entry.screenshotUrl ?: progress?.screenshotUrl.orEmpty(),
                                        episodeUrl = progress?.episodeUrl.orEmpty(),
                                    )
                                },
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(112.dp)
                                    .height(72.dp),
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
                                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                if (entry.episode.isNotBlank()) {
                                    Text(
                                        stringResource(
                                            Res.string.library_episode_number,
                                            entry.episode,
                                        ),
                                    )
                                }
                                entry.timingLabel()?.let { Text(it) }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        entry.watchedAtLabel(LocalNowMillis.current()).orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    ContinueWatchingOverlayButton(
                                        contentDescription = stringResource(
                                            Res.string.library_mobile_details_content_description,
                                        ),
                                        onClick = { onDetailsSelected(entry) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (items.loadState.append is LoadState.Loading) {
                item {
                    HistoryMessage(
                        null,
                        loading = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryMessage(
    text: String?,
    loading: Boolean = false,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (loading) {
            YummyLoadingIndicator()
        } else {
            Text(
                text.orEmpty(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
