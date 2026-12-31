package su.afk.yummy.tv.feature.home.ui.tv.view.dashboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeed
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_season_title
import su.afk.yummy.tv.feature.home.ui.tv.view.ContinueWatchingSection
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeCarousel
import su.afk.yummy.tv.feature.home.ui.tv.view.HomeSectionHeader
import su.afk.yummy.tv.feature.home.utils.toSectionType
import kotlin.time.Duration

internal const val SECTION_HERO = "__hero"
internal const val ROW_CONTINUE_WATCHING = "continue_watching"
internal const val ROW_HERO = "hero_carousel"

internal sealed interface HomeDashboardRow {
    data object ContinueWatching : HomeDashboardRow

    data object Hero : HomeDashboardRow

    data class Section(val index: Int) : HomeDashboardRow
}

internal fun resolveHomeDashboardRows(
    blocks: List<HomeBlockKind>,
    feed: HomeFeed,
    hasContinueWatching: Boolean,
    hasHero: Boolean,
): List<HomeDashboardRow> = blocks.mapNotNull { kind ->
    when (kind) {
        HomeBlockKind.CONTINUE_WATCHING -> HomeDashboardRow.ContinueWatching.takeIf { hasContinueWatching }
        HomeBlockKind.HERO -> HomeDashboardRow.Hero.takeIf { hasHero }
        else -> kind.toSectionType()
            ?.let { type -> feed.sections.indexOfFirst { it.type == type } }
            ?.takeIf { it >= 0 }
            ?.let { HomeDashboardRow.Section(it) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeDashboardContinueWatchingItem(
    defaultBringIntoViewSpec: BringIntoViewSpec,
    continueWatching: List<HomeContinueWatchingItem>,
    launchingContinueWatchingAnimeId: Int?,
    continueWatchingLazyIdx: Int,
    totalLazyItems: Int,
    lazyColumnState: LazyListState,
    scope: CoroutineScope,
    continueWatchingFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester?,
    onRowFocused: () -> Unit,
    registerFocusHandler: ((suspend () -> Boolean)?) -> Unit,
    onContinueWatchingSelected: (HomeContinueWatchingItem) -> Unit,
    onContinueWatchingLongClick: (HomeContinueWatchingItem) -> Unit,
    onMoveDown: (() -> Unit)?,
) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides defaultBringIntoViewSpec) {
        var rowHadFocus by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier.onFocusChanged { state ->
                val hadFocus = rowHadFocus
                rowHadFocus = state.hasFocus
                if (state.hasFocus) {
                    onRowFocused()
                    if (!hadFocus) {
                        scope.launch { lazyColumnState.scrollToItem(continueWatchingLazyIdx) }
                    }
                }
            },
        ) {
            Column {
                ContinueWatchingSection(
                    items = continueWatching,
                    launchingAnimeId = launchingContinueWatchingAnimeId,
                    onItemSelected = onContinueWatchingSelected,
                    onItemLongClick = onContinueWatchingLongClick,
                    rowFocusRequester = continueWatchingFocusRequester,
                    registerFocusHandler = registerFocusHandler,
                    downFocusRequester = downFocusRequester,
                    onMoveDown = onMoveDown.takeIf { continueWatchingLazyIdx < totalLazyItems - 1 },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeDashboardHeroItem(
    defaultBringIntoViewSpec: BringIntoViewSpec,
    heroItems: List<HomeFeedItem>,
    heroLazyIdx: Int,
    lazyColumnState: LazyListState,
    scope: CoroutineScope,
    rowFocusTimeout: Duration,
    heroFocusRequester: FocusRequester,
    isActiveFocus: Boolean,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onHeroFocused: () -> Unit,
    onItemSelected: (sectionId: String, item: HomeFeedItem) -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides defaultBringIntoViewSpec) {
        var heroRowHasFocus by remember { mutableStateOf(false) }
        var heroEnterScrollJob by remember { mutableStateOf<Job?>(null) }

        fun scrollHeroToTopWhileFocused() {
            heroEnterScrollJob?.cancel()
            heroEnterScrollJob = scope.launch {
                // Пока фокус в hero, держим его у верхней кромки: реагируем на
                // каждое смещение колонки, пока не встанет ровно.
                withTimeoutOrNull(rowFocusTimeout) {
                    snapshotFlow {
                        heroRowHasFocus &&
                            (
                                lazyColumnState.firstVisibleItemIndex != heroLazyIdx ||
                                    lazyColumnState.firstVisibleItemScrollOffset != 0
                                )
                    }.first { needsScroll ->
                        if (needsScroll) lazyColumnState.scrollToItem(heroLazyIdx)
                        !needsScroll
                    }
                }
            }
        }

        Box(
            modifier = Modifier.onFocusChanged { state ->
                val hadFocus = heroRowHasFocus
                heroRowHasFocus = state.hasFocus
                if (state.hasFocus) {
                    onHeroFocused()
                    if (!hadFocus) scrollHeroToTopWhileFocused()
                } else {
                    heroEnterScrollJob?.cancel()
                }
            },
        ) {
            Column {
                HomeSectionHeader(
                    title = stringResource(Res.string.home_season_title),
                    active = isActiveFocus,
                )
                Spacer(Modifier.height(10.dp))
                HomeCarousel(
                    items = heroItems,
                    onItemSelected = onItemSelected,
                    sectionKey = SECTION_HERO,
                    rowFocusRequester = heroFocusRequester,
                    rowIsFocused = isActiveFocus,
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = downFocusRequester,
                    onCarouselFocused = onHeroFocused,
                    onCarouselFocusSettled = ::scrollHeroToTopWhileFocused,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                )
            }
        }
    }
}
