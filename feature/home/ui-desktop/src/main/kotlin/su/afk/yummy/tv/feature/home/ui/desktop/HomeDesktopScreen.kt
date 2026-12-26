package su.afk.yummy.tv.feature.home.ui.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopContinueWatchingCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_hide_recommendation
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_remove_continue
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_undo
import su.afk.yummy.tv.core.designsystem.desktop.desktop_new_selection
import su.afk.yummy.tv.core.designsystem.desktop.desktop_open_link_failed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_recommendations_all
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_title
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.feature.home.resources.Res as HomeRes
import su.afk.yummy.tv.feature.home.resources.home_section_my_new_episodes
import su.afk.yummy.tv.feature.home.ui.desktop.mapper.toHomeNotice
import su.afk.yummy.tv.feature.home.ui.desktop.model.HomeNotice
import su.afk.yummy.tv.feature.home.ui.desktop.utils.formatContinueTime
import su.afk.yummy.tv.feature.home.ui.desktop.view.DesktopHeroBanner
import su.afk.yummy.tv.feature.home.ui.desktop.view.HomeQuickActions

@Composable
fun HomeDesktopScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    LaunchedEffect(Unit) { onEvent(HomeState.Event.ScreenResumed) }
    val listState = rememberLazyListState()
    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)
    val removeContinueLabel = stringResource(Res.string.desktop_home_remove_continue)
    val hideRecommendationLabel = stringResource(Res.string.desktop_home_hide_recommendation)
    val episodeWord = stringResource(Res.string.desktop_episode)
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
                    OutlinedButton(onClick = { onEvent(HomeState.Event.SiteLinkSelected) }, modifier = Modifier.testTag("openSiteLink")) {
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
                            },
                            modifier = Modifier.weight(1f),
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
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                state.announcement?.let { notice ->
                    item(key = "announcement") {
                        OutlinedButton(
                            onClick = { onEvent(HomeState.Event.AnnouncementDismissed) },
                            modifier = Modifier.testTag("homeAnnouncement"),
                        ) {
                            Text(listOfNotNull(notice.title, notice.message, notice.buttonText ?: "×").joinToString(" · "))
                        }
                    }
                }

                state.blocks.forEach { block ->
                    when (block) {
                        HomeBlockKind.QUICK_ACTIONS -> item(key = "quick_actions") {
                            HomeQuickActions(onEvent)
                        }

                        HomeBlockKind.HERO -> {
                            val heroItems = state.feed?.heroItems.orEmpty()
                                .filterNot { it.action is HomeFeedItemAction.OpenVideo }
                            if (heroItems.isNotEmpty()) {
                                item(key = "hero_banner") {
                                    DesktopHeroBanner(
                                        items = heroItems,
                                        onOpen = ::openItem,
                                    )
                                }
                            }
                        }

                        HomeBlockKind.CONTINUE_WATCHING -> {
                            if (state.continueWatching.isNotEmpty()) {
                                item(key = "continue_watching") {
                                    val rowState = rememberLazyListState()
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DesktopSectionHeader(
                                            title = stringResource(Res.string.desktop_continue_watching),
                                        )
                                        LazyRow(
                                            state = rowState,
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            contentPadding = PaddingValues(vertical = 4.dp),
                                        ) {
                                            items(state.continueWatching, key = { "cw_${it.animeId}" }) { entry ->
                                                val imageUrl = entry.screenshotUrl.takeIf { it.isNotBlank() }
                                                    ?: entry.poster?.big
                                                    ?: entry.poster?.medium
                                                    ?: entry.poster?.small
                                                val progress = if (entry.durationMs > 0L) {
                                                    (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f)
                                                } else {
                                                    0f
                                                }
                                                val epLabel = if (entry.episode.isNotBlank()) {
                                                    "$episodeWord ${entry.episode}"
                                                } else {
                                                    ""
                                                }
                                                ContextMenuArea(items = {
                                                    listOf(
                                                        ContextMenuItem(removeContinueLabel) {
                                                            onEvent(HomeState.Event.ContinueWatchingRemoveRequested(entry))
                                                        },
                                                    )
                                                }) {
                                                    DesktopContinueWatchingCard(
                                                        title = entry.animeTitle,
                                                        imageUrl = imageUrl,
                                                        episodeLabel = epLabel,
                                                        timingLabel = formatContinueTime(entry.positionMs, entry.durationMs),
                                                        progress = progress,
                                                        onClick = { onEvent(HomeState.Event.ContinueWatchingSelected(entry)) },
                                                        modifier = Modifier.testTag("title_${entry.animeId}"),
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalScrollbar(
                                            adapter = rememberScrollbarAdapter(rowState),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            sections.filter { it.type.name == block.name }.forEach { section ->
                                val animeItems = section.items.filterNot { it.action is HomeFeedItemAction.OpenVideo }
                                if (animeItems.isNotEmpty()) {
                                    item(key = "sec_${section.type.name}") {
                                        val rowState = rememberLazyListState()
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            DesktopSectionHeader(
                                                title = if (section.type == HomeFeedSectionType.MY_NEW_EPISODES) {
                                                    stringResource(HomeRes.string.home_section_my_new_episodes)
                                                } else {
                                                    section.title
                                                },
                                                action = if (section.type == HomeFeedSectionType.RECOMMENDATIONS) {
                                                    {
                                                        TextButton(
                                                            onClick = { onEvent(HomeState.Event.RecommendationsCatalogSelected) },
                                                            modifier = Modifier.testTag("allRecommendations"),
                                                        ) { Text(stringResource(Res.string.desktop_recommendations_all)) }
                                                    }
                                                } else {
                                                    null
                                                },
                                            )
                                            LazyRow(
                                                state = rowState,
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                contentPadding = PaddingValues(vertical = 4.dp),
                                            ) {
                                                items(animeItems, key = { "${section.type.name}_${it.id}" }) { item ->
                                                    val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                                                    val yearStr = item.year?.toString().orEmpty()
                                                    ContextMenuArea(items = {
                                                        buildList {
                                                            add(ContextMenuItem(detailsLabel) { openItem(item) })
                                                            add(ContextMenuItem(findSimilarLabel) { onEvent(HomeState.Event.SimilarSearchSelected(item.title)) })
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
                                                            onClick = { openItem(item) },
                                                            modifier = Modifier
                                                                .width(cardSize.dp)
                                                                .testTag("title_${item.id}"),
                                                        )
                                                    }
                                                }
                                            }
                                            HorizontalScrollbar(
                                                adapter = rememberScrollbarAdapter(rowState),
                                                modifier = Modifier.fillMaxWidth(),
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
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
