package su.afk.yummy.tv.feature.home.ui.tv.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeed
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.HomeDashboardContinueWatchingItem
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.HomeDashboardHeroItem
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.HomeDashboardRow
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.HomeDashboardRowNavigator
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.ROW_CONTINUE_WATCHING
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.ROW_HERO
import su.afk.yummy.tv.feature.home.ui.tv.view.dashboard.resolveHomeDashboardRows
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun HomeDashboard(
    feed: HomeFeed,
    blocks: List<HomeBlockKind>,
    continueWatching: List<HomeContinueWatchingItem>,
    launchingContinueWatchingAnimeId: Int?,
    onContinueWatchingSelected: (HomeContinueWatchingItem) -> Unit,
    onContinueWatchingLongClick: (HomeContinueWatchingItem) -> Unit = {},
    onItemSelected: (sectionId: String, item: HomeFeedItem) -> Unit,
    requestInitialFocus: Boolean,
    onInitialFocusHandled: () -> Unit,
    onRecommendationLongClick: (HomeFeedItem) -> Unit = {},
) {
    val lazyColumnState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    // Ряды в порядке настроек. Секции нумеруем по исходному списку, чтобы ключи рядов (а с ними
    // и возврат фокуса) не зависели от порядка блоков.
    val rows = remember(blocks, feed.sections, continueWatching.isNotEmpty(), feed.heroItems.isNotEmpty()) {
        resolveHomeDashboardRows(
            blocks = blocks,
            feed = feed,
            hasContinueWatching = continueWatching.isNotEmpty(),
            hasHero = feed.heroItems.isNotEmpty(),
        )
    }
    // LazyColumn item indices used for row-level focus restoration.
    val totalLazyItems = rows.size
    val continueWatchingLazyIdx = remember(rows) { rows.indexOf(HomeDashboardRow.ContinueWatching) }
    val heroLazyIdx = remember(rows) { rows.indexOf(HomeDashboardRow.Hero) }
    var columnHasFocus by remember { mutableStateOf(false) }
    // Ряд запоминается по стабильному ключу, а не по индексу LazyColumn: состав рядов
    // динамический ("Продолжить просмотр" может появиться/исчезнуть между уходом и
    // возвратом), и сохранённый индекс указывал бы уже на другой ряд.
    var lastFocusedRowKey by rememberSaveable { mutableStateOf<String?>(null) }
    var lastFocusedSectionItemKeys by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }
    val homeContentFocusRequester = remember { FocusRequester() }
    val continueWatchingFocusRequester = remember { FocusRequester() }
    val heroFocusRequester = remember { FocusRequester() }
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    val sectionFocusRequesters = remember(feed.sections.size) { List(feed.sections.size) { FocusRequester() } }
    // FocusRequester ряда прикреплён к конкретной карточке вложенного LazyRow, и после
    // обновления фида карточка восстановления может оказаться вне скомпонованного окна ряда —
    // тогда requestFocus() фейлится до таймаута и фокус «залипает» в текущем ряду. Ряды
    // регистрируют обработчик, который сначала подкручивает вложенный ряд к нужной карточке.
    val rowFocusHandlers = remember { mutableMapOf<String, suspend () -> Boolean>() }

    val navigator = remember(feed, rows, sectionFocusRequesters) {
        HomeDashboardRowNavigator(
            feed = feed,
            rows = rows,
            continueWatchingFocusRequester = continueWatchingFocusRequester,
            heroFocusRequester = heroFocusRequester,
            sectionFocusRequesters = sectionFocusRequesters,
            rowFocusHandlers = rowFocusHandlers,
            lazyColumnState = lazyColumnState,
            scope = scope,
            rowFocusTimeout = ROW_FOCUS_TIMEOUT,
            getLastFocusedRowKey = { lastFocusedRowKey },
            setLastFocusedRowKey = { lastFocusedRowKey = it },
        )
    }

    val preferredContentFocusRequester = navigator.focusRequesterForLazyIndex(navigator.focusedLazyIndex())
    DisposableEffect(preferredContentFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredContentFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    // Фокус держал лоадер главной — после загрузки переносим его на запомненный ряд
    // (при первом входе — «Продолжить просмотр»), не полагаясь на стартовую попытку скаффолда.
    LaunchedEffect(requestInitialFocus) {
        if (!requestInitialFocus) return@LaunchedEffect
        navigator.requestRowFocus(navigator.focusedLazyIndex())
        onInitialFocusHandled()
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides HomeColumnNoAutoBringIntoViewSpec) {
        LazyColumn(
            state = lazyColumnState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_feed")
                .focusRequester(homeContentFocusRequester)
                .background(MaterialTheme.colorScheme.background)
                .padding(top = 12.dp)
                .focusProperties { mainMenuFocusRequester?.let { left = it } }
                .tvFocusRestorer(fallback = preferredContentFocusRequester)
                .onFocusChanged { columnHasFocus = it.hasFocus },
            contentPadding = PaddingValues(bottom = 520.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            rows.forEachIndexed { lazyIdx, row ->
                when (row) {
                    HomeDashboardRow.ContinueWatching ->
                        item(key = ROW_CONTINUE_WATCHING, contentType = "continue_watching") {
                            HomeDashboardContinueWatchingItem(
                                defaultBringIntoViewSpec = defaultBringIntoViewSpec,
                                continueWatching = continueWatching,
                                launchingContinueWatchingAnimeId = launchingContinueWatchingAnimeId,
                                continueWatchingLazyIdx = continueWatchingLazyIdx,
                                totalLazyItems = totalLazyItems,
                                lazyColumnState = lazyColumnState,
                                scope = scope,
                                continueWatchingFocusRequester = continueWatchingFocusRequester,
                                downFocusRequester = navigator.nextRowFocusRequester(continueWatchingLazyIdx),
                                onRowFocused = { lastFocusedRowKey = ROW_CONTINUE_WATCHING },
                                registerFocusHandler = { navigator.registerFocusHandler(ROW_CONTINUE_WATCHING, it) },
                                onContinueWatchingSelected = onContinueWatchingSelected,
                                onContinueWatchingLongClick = onContinueWatchingLongClick,
                                onMoveDown = { navigator.requestRowFocus(continueWatchingLazyIdx + 1) },
                            )
                        }

                    HomeDashboardRow.Hero ->
                        item(key = ROW_HERO, contentType = "hero") {
                            HomeDashboardHeroItem(
                                defaultBringIntoViewSpec = defaultBringIntoViewSpec,
                                heroItems = feed.heroItems,
                                heroLazyIdx = heroLazyIdx,
                                lazyColumnState = lazyColumnState,
                                scope = scope,
                                rowFocusTimeout = ROW_FOCUS_TIMEOUT,
                                heroFocusRequester = heroFocusRequester,
                                isActiveFocus = columnHasFocus && lastFocusedRowKey == ROW_HERO,
                                upFocusRequester = navigator.previousRowFocusRequester(heroLazyIdx),
                                downFocusRequester = navigator.nextRowFocusRequester(heroLazyIdx),
                                onHeroFocused = { lastFocusedRowKey = ROW_HERO },
                                onItemSelected = onItemSelected,
                                onMoveUp = if (heroLazyIdx > 0) {
                                    { navigator.requestRowFocus(heroLazyIdx - 1) }
                                } else {
                                    null
                                },
                                onMoveDown = if (heroLazyIdx < totalLazyItems - 1) {
                                    { navigator.requestRowFocus(heroLazyIdx + 1) }
                                } else {
                                    null
                                },
                            )
                        }

                    is HomeDashboardRow.Section -> {
                        val section = feed.sections[row.index]
                        val rowKey = navigator.sectionKey(row.index)
                        item(key = rowKey, contentType = "section") {
                            CompositionLocalProvider(LocalBringIntoViewSpec provides defaultBringIntoViewSpec) {
                                HomeDashboardSectionRow(
                                    section = section,
                                    rowKey = rowKey,
                                    rowIsFocused = columnHasFocus && lastFocusedRowKey == rowKey,
                                    rowFocusRequester = sectionFocusRequesters[row.index],
                                    restoreItemKey = lastFocusedSectionItemKeys[rowKey],
                                    showYear = section.type == HomeFeedSectionType.RECOMMENDATIONS,
                                    bottomPadding = if (lazyIdx == totalLazyItems - 1) 96.dp else 20.dp,
                                    upFocusRequester = navigator.previousRowFocusRequester(lazyIdx),
                                    downFocusRequester = navigator.nextRowFocusRequester(lazyIdx),
                                    onRowFocused = { justEntered ->
                                        lastFocusedRowKey = rowKey
                                        // Авто-подскролл колонки отключён (HomeColumnNoAutoBringIntoViewSpec),
                                        // поэтому при входе в ряд выравниваем колонку вручную — фокус может
                                        // прийти в обход requestRowFocus (focusProperties.up, focus search при
                                        // восстановлении после возврата в Home).
                                        if (justEntered) scope.launch { lazyColumnState.scrollToItem(lazyIdx) }
                                    },
                                    registerFocusHandler = { navigator.registerFocusHandler(rowKey, it) },
                                    onItemSelected = onItemSelected,
                                    // Управлять видимостью можно только рекомендациями.
                                    onItemLongClick = onRecommendationLongClick
                                        .takeIf { section.type == HomeFeedSectionType.RECOMMENDATIONS },
                                    onFocusedItemKeyChanged = { itemKey ->
                                        lastFocusedSectionItemKeys = lastFocusedSectionItemKeys + (rowKey to itemKey)
                                    },
                                    onMoveUp = if (lazyIdx > 0) {
                                        { navigator.requestRowFocus(lazyIdx - 1) }
                                    } else {
                                        null
                                    },
                                    onMoveDown = if (lazyIdx < totalLazyItems - 1) {
                                        { navigator.requestRowFocus(lazyIdx + 1) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private object HomeColumnNoAutoBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = 0f
}

private val ROW_FOCUS_TIMEOUT = 500.milliseconds
