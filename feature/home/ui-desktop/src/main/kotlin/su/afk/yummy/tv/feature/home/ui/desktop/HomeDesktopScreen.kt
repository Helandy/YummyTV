package su.afk.yummy.tv.feature.home.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHomeSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_open_link_failed
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.mapper.toHomeEventOrNull
import su.afk.yummy.tv.feature.home.ui.desktop.mapper.toHomeNotice
import su.afk.yummy.tv.feature.home.ui.desktop.model.HomeNotice
import su.afk.yummy.tv.feature.home.ui.desktop.view.DesktopHeroBanner
import su.afk.yummy.tv.feature.home.ui.desktop.view.HomeQuickActions
import su.afk.yummy.tv.feature.home.ui.desktop.view.feed.HomeDesktopAnnouncementCard
import su.afk.yummy.tv.feature.home.ui.desktop.view.feed.HomeDesktopContinueWatchingRow
import su.afk.yummy.tv.feature.home.ui.desktop.view.feed.HomeDesktopNoticesBar
import su.afk.yummy.tv.feature.home.ui.desktop.view.feed.HomeDesktopSectionRow

@Composable
fun HomeDesktopScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    LaunchedEffect(Unit) { onEvent(HomeState.Event.ScreenResumed) }
    val listState = rememberLazyListState()
    val openLinkError = stringResource(Res.string.desktop_open_link_failed)
    val notices = remember(effect) { mutableStateListOf<HomeNotice>() }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(effect, uriHandler, openLinkError) {
        var sequence = 0L
        effect.collect { message ->
            val notice = if (message is HomeState.Effect.OpenUri) {
                if (runCatching { uriHandler.openUri(message.uri) }.isFailure) {
                    HomeNotice(++sequence, UiText.Plain(openLinkError))
                } else {
                    null
                }
            } else {
                message.toHomeNotice(++sequence)
            }
            if (notice != null) {
                notices.add(notice)
                launch {
                    delay(4_500)
                    notices.remove(notice)
                }
            }
        }
    }

    val sections = state.feed?.sections.orEmpty().filter { it.items.isNotEmpty() }
    val openItem: (HomeFeedItem) -> Unit = { item -> item.toHomeEventOrNull()?.let(onEvent) }
    val hasContent =
        !state.feed?.heroItems.isNullOrEmpty() || sections.isNotEmpty() || state.continueWatching.isNotEmpty()

    BaseDesktopScreen(
        isLoading = state.isLoading && !hasContent,
        isEmpty = !state.isLoading && !hasContent && state.error == null,
        error = if (state.error != null && !hasContent) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(HomeState.Event.RetrySelected) },
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 20.dp),
        topBarSpacing = if (notices.isEmpty()) 0.dp else 12.dp,
        loadingContent = { DesktopHomeSkeleton() },
        topBar = {
            HomeDesktopNoticesBar(
                notices = notices,
                pendingContinueWatchingRemovalIds = state.pendingContinueWatchingRemovalIds,
                onUndo = { notice, undo ->
                    onEvent(undo)
                    notices.remove(notice)
                },
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                state.announcement?.let { notice ->
                    item(key = "announcement") {
                        HomeDesktopAnnouncementCard(
                            title = notice.title,
                            message = notice.message,
                            buttonText = notice.buttonText,
                            onDismiss = { onEvent(HomeState.Event.AnnouncementDismissed) },
                        )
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
                                    DesktopHeroBanner(items = heroItems, onOpen = openItem)
                                }
                            }
                        }

                        HomeBlockKind.CONTINUE_WATCHING -> {
                            if (state.continueWatching.isNotEmpty()) {
                                item(key = "continue_watching") {
                                    HomeDesktopContinueWatchingRow(
                                        entries = state.continueWatching,
                                        onEvent = onEvent,
                                    )
                                }
                            }
                        }

                        else -> {
                            sections.filter { it.type.name == block.name }.forEach { section ->
                                val animeItems = section.items.filterNot { it.action is HomeFeedItemAction.OpenVideo }
                                if (animeItems.isNotEmpty()) {
                                    item(key = "sec_${section.type.name}") {
                                        HomeDesktopSectionRow(
                                            section = section,
                                            animeItems = animeItems,
                                            cardSize = cardSize,
                                            pendingRecommendationIds = state.pendingRecommendationIds,
                                            onOpenItem = openItem,
                                            onEvent = onEvent,
                                        )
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
