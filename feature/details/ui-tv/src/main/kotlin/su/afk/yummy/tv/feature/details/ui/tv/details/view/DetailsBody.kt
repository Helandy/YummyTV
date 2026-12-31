package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.DetailsBodyLifecycleEffects
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.HERO_HINT_FOCUS_KEY
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.detailsFeedSections
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.hasHeroChipsData
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.rememberDetailsBodyFocusCoordinator
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.rememberRestoringBringIntoViewSpec
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.resolveHiddenDetailsActions
import su.afk.yummy.tv.feature.details.ui.tv.details.view.body.resolveVisibleDetailsFeedSections

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DetailsBody(
    state: DetailsState.State,
    details: AnimeDetails,
    videosState: VideosUiState,
    isWatchLoading: Boolean,
    watchProgress: DetailsWatchProgressIndex,
    isInLibrary: Boolean,
    isFavorite: Boolean,
    libraryList: UserAnimeList?,
    userRating: Int?,
    canSubscribe: Boolean,
    restoreButtonFocusRequest: Int,
    onEvent: (DetailsState.Event) -> Unit,
    onWatchSelected: () -> Unit,
    onWatchLongClick: (String) -> Unit,
    onLibraryToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onSubscriptionsSelected: () -> Unit,
    onFullDetailsSelected: () -> Unit,
    onEpisodesSelected: () -> Unit,
    onTrailersSelected: () -> Unit,
    onSimilarSelected: () -> Unit,
    onViewingOrderSelected: () -> Unit,
    onScreenshotsSelected: () -> Unit,
    onRatingScreenSelected: () -> Unit,
    onCollectionsSelected: () -> Unit,
    onCommentsSelected: () -> Unit,
    onReviewsSelected: () -> Unit,
    onBloggerVideosSelected: () -> Unit,
    onInfoSelected: () -> Unit,
    /** Кубик «ещё случайный тайтл»; `null` — деталка открыта не из кубика каталога. */
    onRandomAnimeSelected: (() -> Unit)?,
    isRandomAnimeLoading: Boolean,
) {
    val focus = rememberDetailsBodyFocusCoordinator()
    val scope = rememberCoroutineScope()
    // Позиция ленты запоминается по мере прокрутки и применяется при создании состояния, чтобы экран сразу
    // открывался на нужном месте, а не прокручивался на глазах после восстановления фокуса.
    var savedScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    val listState = remember { LazyListState(savedScrollIndex, savedScrollOffset) }
    // Пока фокус не вернулся в ленту, хиро не берёт его: иначе система на миг фокусирует кнопки,
    // и лента сама прокручивается к ним, а потом дёргается обратно.
    val isRestoringFocusState = remember { mutableStateOf(focus.restoreTarget != null) }
    var isRestoringFocus by isRestoringFocusState

    DetailsBodyLifecycleEffects(
        listState = listState,
        animeId = details.id,
        scope = scope,
        getLastFocusTarget = { focus.lastFocusTarget },
        getRestoreTarget = { focus.restoreTarget },
        onSaveRestoreTarget = focus::updateRestoreTarget,
        onScrollSaved = { index, offset ->
            savedScrollIndex = index
            savedScrollOffset = offset
        },
        onRestoringFocusFinished = { isRestoringFocus = false },
        requesterFor = focus::requesterFor,
        onEvent = onEvent,
    )

    // Студии/жанры и описание на ТВ живут в хиро: настройка блоков их только скрывает.
    val showHeroChips = DetailsSectionKind.INFO in state.sections
    val showHeroDescription = DetailsSectionKind.DESCRIPTION in state.sections
    val hasHeroChips = remember(showHeroChips, details.genres, details.studios, details.creators) {
        hasHeroChipsData(showHeroChips, details)
    }
    val hasScreenshots = state.screenshots.isNotEmpty()
    val hasUniverse = details.viewingOrder.size > 1
    val hasBloggerVideos = details.bloggerVideosCount > 0
    // Пока extras грузятся, кнопки этих секций скрыты, чтобы панель не прыгала, когда секция появится.
    val hiddenActions = remember(hasScreenshots) { resolveHiddenDetailsActions(hasScreenshots) }

    // Разделы ленты под хиро в порядке из настроек — только те, что сейчас есть что показать.
    val feedSections = remember(
        state.sections,
        hasScreenshots,
        details.trailersCount,
        state.trailers.size,
        hasBloggerVideos,
        hasUniverse,
        state.collections.size,
        details.reviewsCount,
    ) {
        resolveVisibleDetailsFeedSections(
            sections = state.sections,
            details = details,
            state = state,
            hasScreenshots = hasScreenshots,
            hasBloggerVideos = hasBloggerVideos,
            hasUniverse = hasUniverse,
        )
    }

    val neighbors: (Int) -> Modifier = { position ->
        focus.feedFocusNeighbors(
            position = position,
            feedSections = feedSections,
            hasHeroChips = hasHeroChips,
            showSectionsHint = state.showSectionsHint,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Хиро чуть ниже экрана: заголовок первой секции выглядывает снизу и подсказывает, что лента есть.
        val heroHeight = maxHeight - HeroPeekHeight
        val restoringSpec = rememberRestoringBringIntoViewSpec(isRestoringFocusState)
        CompositionLocalProvider(LocalBringIntoViewSpec provides restoringSpec) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(key = "hero", contentType = "hero") {
                    DetailsHero(
                        modifier = neighbors(-1)
                            .focusProperties { canFocus = !isRestoringFocus }
                            .onFocusChanged { focus.onHeroFocused(it.hasFocus) },
                        details = details,
                        hasScreenshots = hasScreenshots,
                        minHeight = heroHeight,
                        hintFocusRequester = focus.requesterFor(HERO_HINT_FOCUS_KEY),
                        // Без ключа уход с чипа обнулял бы цель, хиро считало бы, что фокус потерян,
                        // и возвращало его на кнопки.
                        onHintFocused = focus::onHintFocused,
                        downFocusRequester = focus.barFocusRequester,
                        isInLibrary = isInLibrary,
                        isFavorite = isFavorite,
                        libraryList = libraryList,
                        userRating = userRating,
                        videosState = videosState,
                        isWatchLoading = isWatchLoading,
                        showContinueDubbingHint = state.showContinueDubbingHint,
                        watchProgress = watchProgress,
                        canSubscribe = canSubscribe,
                        restoreButtonFocusRequest = restoreButtonFocusRequest,
                        hiddenActions = hiddenActions,
                        // restoreTarget держит цель, пока система не успела отдать фокус хиро
                        // и стереть lastFocusTarget.
                        focusOnResume = focus.lastFocusTarget == null && focus.restoreTarget == null,
                        showSectionsHint = state.showSectionsHint,
                        onSectionsHintDismissed = { onEvent(DetailsState.Event.SectionsHintDismissed) },
                        onWatchSelected = onWatchSelected,
                        onWatchLongClick = onWatchLongClick,
                        onLibraryToggle = onLibraryToggle,
                        onFavoriteToggle = onFavoriteToggle,
                        onSubscriptionsSelected = onSubscriptionsSelected,
                        onFullDetailsSelected = onFullDetailsSelected,
                        onEpisodesSelected = onEpisodesSelected,
                        onTrailersSelected = onTrailersSelected,
                        onSimilarSelected = onSimilarSelected,
                        onViewingOrderSelected = onViewingOrderSelected,
                        onScreenshotsSelected = onScreenshotsSelected,
                        onRatingScreenSelected = onRatingScreenSelected,
                        onCollectionsSelected = onCollectionsSelected,
                        onCommentsSelected = onCommentsSelected,
                        onReviewsSelected = onReviewsSelected,
                        onBloggerVideosSelected = onBloggerVideosSelected,
                        onInfoSelected = onInfoSelected,
                        onRandomAnimeSelected = onRandomAnimeSelected,
                        isRandomAnimeLoading = isRandomAnimeLoading,
                        onGenreSelected = { onEvent(DetailsState.Event.GenreSelected(it)) },
                        onStudioSelected = { id, url -> onEvent(DetailsState.Event.StudioSelected(id, url)) },
                        onDirectorSelected = { onEvent(DetailsState.Event.DirectorSelected(it)) },
                        chipFocusModifier = { focus.heroChipFocus(it) },
                        chipsEntryFocusRequester = if (hasHeroChips) focus.requesterFor("chips:0") else null,
                        barLastRowFocusRequester = focus.barLastRowFocusRequester,
                        descriptionFocusModifier = focus.descriptionHeadFocus(hasHeroChips),
                        descriptionTailFocusModifier = focus.descriptionTailFocus(),
                        showChips = showHeroChips,
                        showDescription = showHeroDescription,
                    )
                }
                detailsFeedSections(
                    feedSections = feedSections,
                    state = state,
                    details = details,
                    userRating = userRating,
                    hasBloggerVideos = hasBloggerVideos,
                    neighborsModifier = neighbors,
                    sectionFocusModifier = { base, key -> focus.sectionFocus(base, key) },
                    rowItemFocus = focus::rowItemFocus,
                    onEvent = onEvent,
                    onTrailersSelected = onTrailersSelected,
                    onBloggerVideosSelected = onBloggerVideosSelected,
                    onRatingScreenSelected = onRatingScreenSelected,
                    onViewingOrderSelected = onViewingOrderSelected,
                    onSimilarSelected = onSimilarSelected,
                    onCollectionsSelected = onCollectionsSelected,
                    onReviewsSelected = onReviewsSelected,
                    onCommentsSelected = onCommentsSelected,
                )
            }
        }
    }
}

private val HeroPeekHeight = 96.dp
