package su.afk.yummy.tv.feature.home.desktop

import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.home.resources.home_section_my_new_episodes
import su.afk.yummy.tv.feature.home.resources.Res as HomeRes
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_remove_continue
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_hide_recommendation
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_undo
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_open_link_failed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_title
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_recommendations_all
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home
import su.afk.yummy.tv.core.designsystem.desktop.desktop_new_selection
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.feature.home.HomeState

internal data class HomeNotice(val serial: Long, val message: UiText, val undo: HomeState.Event? = null) {
    fun canUndo(pendingRemovalIds: Set<Int>): Boolean = when (val action = undo) {
        null -> false
        is HomeState.Event.ContinueWatchingRemoveUndone -> action.animeId in pendingRemovalIds
        else -> true
    }
}

internal fun HomeState.Effect.toHomeNotice(serial: Long): HomeNotice? = when (this) {
    is HomeState.Effect.ShowToast -> HomeNotice(serial, message)
    is HomeState.Effect.ShowRecommendationUndo -> HomeNotice(serial, message, HomeState.Event.RecommendationRestoreRequested(animeId))
    is HomeState.Effect.ShowContinueWatchingUndo -> HomeNotice(serial, message, HomeState.Event.ContinueWatchingRemoveUndone(animeId))
    is HomeState.Effect.OpenUri -> null
}

@Composable
fun HomeDesktopScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
    cardSize: Int,
    grid: LazyGridState,
    onOpenAnime: (animeId: Int, title: String, posterUrl: String?, year: String, rating: Double?, description: String) -> Unit,
    onSearchSimilar: (String) -> Unit,
    onOpenSiteLink: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenPosts: () -> Unit,
    onOpenBloggers: () -> Unit,
) {
    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)
    val removeContinueLabel = stringResource(Res.string.desktop_home_remove_continue)
    val hideRecommendationLabel = stringResource(Res.string.desktop_home_hide_recommendation)
    val openLinkError = stringResource(Res.string.desktop_open_link_failed)
    val notices = remember(effect) { mutableStateListOf<HomeNotice>() }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(effect, uriHandler, openLinkError) {
        var sequence = 0L
        effect.collect { message ->
            if (message is HomeState.Effect.OpenUri) {
                val opened = runCatching { uriHandler.openUri(message.uri) }.isSuccess
                if (!opened) {
                    val notice = HomeNotice(++sequence, UiText.Plain(openLinkError))
                    notices.add(notice)
                    launch { delay(4_500); notices.remove(notice) }
                }
                return@collect
            }
            val notice = message.toHomeNotice(++sequence)
            if (notice != null) {
                notices.add(notice)
                launch { delay(4_500); notices.remove(notice) }
            }
        }
    }

    val sections = state.feed?.sections.orEmpty().filter { it.items.isNotEmpty() }
    fun openItem(item: HomeFeedItem) {
        val event = item.toHomeEventOrNull() ?: return
        onEvent(event)
        if (event is HomeState.Event.AnimeSelected) {
            onOpenAnime(
                event.seriesId, item.title, item.poster?.big ?: item.poster?.medium ?: item.poster?.small,
                item.year?.toString().orEmpty(), item.rating, item.description
            )
        }
    }

    val hasContent = !state.feed?.heroItems.isNullOrEmpty() || sections.isNotEmpty() || state.continueWatching.isNotEmpty()

    BaseDesktopScreen(
        isLoading = state.isLoading && !hasContent,
        isEmpty = !state.isLoading && !hasContent && state.error == null,
        error = if (state.error != null && !hasContent) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(HomeState.Event.RetrySelected) },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_home),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenSiteLink, modifier = Modifier.testTag("openSiteLink")) {
                        Text(stringResource(Res.string.desktop_site_link_title))
                    }
                    OutlinedButton(
                        onClick = { onEvent(HomeState.Event.RefreshRequested) },
                        modifier = Modifier.testTag("newSelection"),
                    ) {
                        Icon(DesktopIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.desktop_new_selection))
                    }
                }
            }
            notices.forEach { notice ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            when (val text = notice.message) {
                                is UiText.Plain -> text.value
                                is UiText.ComposeRes -> stringResource(text.resource, *text.args.toTypedArray())
                                else -> text.toString()
                            }, modifier = Modifier.weight(1f)
                        )
                        val undo = notice.undo
                        // Continue-watching removal is only reversible while the shared job is pending.
                        if (undo != null && notice.canUndo(state.pendingContinueWatchingRemovalIds)) {
                            TextButton(onClick = { onEvent(undo); notices.remove(notice) }, modifier = Modifier.testTag("homeUndo_${notice.serial}")) {
                                Text(stringResource(Res.string.desktop_home_undo))
                            }
                        }
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(cardSize.dp),
                state = grid,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                state.announcement?.let { notice ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(onClick = { onEvent(HomeState.Event.AnnouncementDismissed) }, modifier = Modifier.testTag("homeAnnouncement")) {
                            Text(listOfNotNull(notice.title, notice.message, notice.buttonText ?: "×").joinToString(" · "))
                        }
                    }
                }
                state.blocks.forEach { block ->
                    when (block) {
                        HomeBlockKind.QUICK_ACTIONS -> item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onOpenReviews, modifier = Modifier.testTag("openReviewsFeed")) {
                                    Text(stringResource(Res.string.community_reviews))
                                }
                                OutlinedButton(onClick = onOpenPosts, modifier = Modifier.testTag("openPosts")) {
                                    Text(stringResource(Res.string.desktop_posts))
                                }
                                OutlinedButton(onClick = onOpenBloggers, modifier = Modifier.testTag("openBloggerVideos")) {
                                    Text(stringResource(Res.string.desktop_blogger_videos))
                                }
                            }
                        }

                        HomeBlockKind.HERO -> {
                            items(
                                state.feed?.heroItems.orEmpty().filterNot { it.action is HomeFeedItemAction.OpenVideo },
                                key = { "hero_${it.action}" }) { item ->
                                DesktopPosterCard(
                                    title = item.title,
                                    posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small,
                                    year = item.year?.toString().orEmpty(),
                                    rating = item.rating,
                                    type = null,
                                    episodesLabel = null,
                                    onClick = { openItem(item) },
                                    modifier = Modifier.testTag("hero_${item.id}"),
                                )
                            }
                        }

                        HomeBlockKind.CONTINUE_WATCHING -> {
                            if (state.continueWatching.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        text = stringResource(Res.string.desktop_continue_watching),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                items(state.continueWatching, key = { "cw_${it.animeId}" }) { entry ->
                                    val posterUrl = entry.poster?.big ?: entry.poster?.medium ?: entry.poster?.small
                                    ContextMenuArea(items = {
                                        listOf(ContextMenuItem(removeContinueLabel) { onEvent(HomeState.Event.ContinueWatchingRemoveRequested(entry)) })
                                    }) {
                                        DesktopPosterCard(
                                            title = entry.animeTitle,
                                            posterUrl = posterUrl,
                                            year = "",
                                            rating = null,
                                            type = null,
                                            episodesLabel = entry.episode.takeIf { it.isNotBlank() },
                                            onClick = { onEvent(HomeState.Event.ContinueWatchingSelected(entry)) },
                                            modifier = Modifier.testTag("title_${entry.animeId}"),
                                        )
                                    }
                                }
                            }

                        }

                        else -> {
                            sections.filter { it.type.name == block.name }.forEach { section ->
                                val animeItems = section.items.filterNot { it.action is HomeFeedItemAction.OpenVideo }
                                if (animeItems.isNotEmpty()) {
                                    item(key = "sec_${section.type.name}", span = { GridItemSpan(maxLineSpan) }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(text = if (section.type == HomeFeedSectionType.MY_NEW_EPISODES) stringResource(HomeRes.string.home_section_my_new_episodes) else section.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                            if (section.type == HomeFeedSectionType.RECOMMENDATIONS) {
                                                TextButton(
                                                    onClick = { onEvent(HomeState.Event.RecommendationsCatalogSelected) },
                                                    modifier = Modifier.testTag("allRecommendations"),
                                                ) { Text(stringResource(Res.string.desktop_recommendations_all)) }
                                            }
                                        }
                                    }
                                    items(animeItems, key = { "${section.type.name}_${it.id}" }) { item ->
                                        val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                                        val yearStr = item.year?.toString().orEmpty()
                                        ContextMenuArea(items = {
                                            buildList {
                                                add(ContextMenuItem(detailsLabel) {
                                                    openItem(item)
                                                })
                                                add(ContextMenuItem(findSimilarLabel) { onSearchSimilar(item.title) })
                                                if (section.type == HomeFeedSectionType.RECOMMENDATIONS && item.id !in state.pendingRecommendationIds) {
                                                    add(ContextMenuItem(hideRecommendationLabel) { onEvent(HomeState.Event.RecommendationHideRequested(item.id)) })
                                                }
                                            }
                                        }) {
                                            DesktopPosterCard(
                                                title = item.title,
                                                posterUrl = posterUrl,
                                                year = yearStr,
                                                rating = item.rating,
                                                type = null,
                                                episodesLabel = item.episodeNumber?.toString(),
                                                onClick = {
                                                    openItem(item)
                                                },
                                                modifier = Modifier.testTag("title_${item.id}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(grid),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
