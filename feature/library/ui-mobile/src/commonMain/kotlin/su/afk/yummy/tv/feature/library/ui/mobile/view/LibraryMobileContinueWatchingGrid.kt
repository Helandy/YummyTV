package su.afk.yummy.tv.feature.library.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.motion.gridItemMotion
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_episode_number
@Composable
internal fun LibraryMobileContinueWatchingGrid(
    entries: List<HomeContinueWatchingItem>,
    launchingAnimeId: Int?,
    cardSize: LibraryContinueWatchingCardSize,
    showRemoteLoader: Boolean,
    isEmpty: Boolean,
    remoteError: String?,
    isRemoteLoading: Boolean,
    onRetry: () -> Unit,
    onEntrySelected: (HomeContinueWatchingItem) -> Unit,
    onDetailsSelected: (HomeContinueWatchingItem) -> Unit,
    onDeleteSelected: (HomeContinueWatchingItem) -> Unit,
    onOpenCatalog: () -> Unit,
) {
    val spacing = cardSize.mobileGridSpacing
    LazyVerticalGrid(
        columns = GridCells.Adaptive(cardSize.mobileGridMinWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 12.dp,
            end = 16.dp,
            bottom = MobileBottomBarDefaults.contentBottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        if (showRemoteLoader) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LibraryMobileLoadingIndicator()
            }
        }

        if (isEmpty && !showRemoteLoader) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LibraryMobileEmptyList(onOpenCatalog = onOpenCatalog)
            }
        }

        items(
            items = entries,
            key = { entry -> "${entry.animeId}-${entry.episode}" },
        ) { entry ->
            val episodeLabel = stringResource(
                Res.string.library_episode_number,
                entry.episode.ifBlank { "?" },
            )
            LibraryMobileContinueWatchingCard(
                entry = entry,
                episodeLabel = episodeLabel,
                isLoading = entry.animeId == launchingAnimeId,
                modifier = gridItemMotion().fillMaxWidth(),
                onDetails = { onDetailsSelected(entry) },
                onDelete = { onDeleteSelected(entry) },
                onClick = { onEntrySelected(entry) },
            )
        }

        remoteError?.let { message ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                ErrorBanner(
                    message = message,
                    enabled = !isRemoteLoading,
                    onRetry = onRetry,
                )
            }
        }
    }
}

private val LibraryContinueWatchingCardSize.mobileGridMinWidth: Dp
    get() = when (this) {
        LibraryContinueWatchingCardSize.COMPACT -> 156.dp
        LibraryContinueWatchingCardSize.STANDARD -> 220.dp
        LibraryContinueWatchingCardSize.LARGE -> 320.dp
    }

private val LibraryContinueWatchingCardSize.mobileGridSpacing: Dp
    get() = when (this) {
        LibraryContinueWatchingCardSize.COMPACT -> 6.dp
        LibraryContinueWatchingCardSize.STANDARD,
        LibraryContinueWatchingCardSize.LARGE,
        -> 12.dp
    }
