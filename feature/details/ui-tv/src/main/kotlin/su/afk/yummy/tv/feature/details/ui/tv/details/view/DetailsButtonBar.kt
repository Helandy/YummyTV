package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.ui.tv.details.view.bar.DetailsPrimaryButtonRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.bar.DetailsSecondaryButtonRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.bar.LabeledDetailsActions
import su.afk.yummy.tv.feature.details.ui.tv.details.view.bar.PrimaryDetailsActions
import su.afk.yummy.tv.feature.details.ui.tv.details.view.bar.buildDetailsBarButtons
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget
import su.afk.yummy.tv.feature.details.utils.resolveDetailsWatchRestart

@Composable
internal fun DetailsButtonBar(
    details: AnimeDetails,
    hasScreenshots: Boolean,
    isInLibrary: Boolean,
    isFavorite: Boolean,
    libraryList: UserAnimeList?,
    videosState: VideosUiState,
    isWatchLoading: Boolean,
    showContinueDubbingHint: Boolean,
    watchProgress: DetailsWatchProgressIndex,
    canSubscribe: Boolean,
    restoreFocusRequest: Int,
    hiddenActions: Set<DetailsButtonAction>,
    focusOnResume: Boolean,
    firstFocusRequester: FocusRequester,
    bottomFocusRequester: FocusRequester?,
    /** Первая кнопка нижнего ряда — вход в бар снизу (из описания, из ленты). */
    lastRowEntryFocusRequester: FocusRequester,
    onWatchSelected: () -> Unit,
    onWatchLongClick: (String) -> Unit,
    onLibraryToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onSubscriptionsSelected: () -> Unit,
    onDetailsSelected: () -> Unit,
    onEpisodesSelected: () -> Unit,
    onTrailersSelected: () -> Unit,
    onSimilarSelected: () -> Unit,
    onViewingOrderSelected: () -> Unit,
    onScreenshotsSelected: () -> Unit,
    onRatingSelected: () -> Unit,
    onCollectionsSelected: () -> Unit,
    onCommentsSelected: () -> Unit,
    onReviewsSelected: () -> Unit,
    onBloggerVideosSelected: () -> Unit,
    onRandomAnimeSelected: (() -> Unit)?,
    isRandomAnimeLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val continueTarget = remember(details.id, videosState, watchProgress) {
        (videosState as? VideosUiState.Content)?.let { content ->
            resolveDetailsContinueTarget(
                animeId = details.id,
                videos = content.videos,
                watchProgress = watchProgress,
            )
        }
    }
    val watchRestart = remember(details.id, videosState, watchProgress, details.status) {
        (videosState as? VideosUiState.Content)?.let { content ->
            resolveDetailsWatchRestart(
                animeId = details.id,
                videos = content.videos,
                watchProgress = watchProgress,
                status = details.status,
            )
        }
    }
    val continueEpisode = continueTarget?.video?.episode?.takeIf {
        it.isNotBlank() && watchRestart == null && !isWatchLoading
    }

    val buttons = buildDetailsBarButtons(
        details = details,
        hasScreenshots = hasScreenshots,
        isInLibrary = isInLibrary,
        isFavorite = isFavorite,
        libraryList = libraryList,
        videosState = videosState,
        isWatchLoading = isWatchLoading,
        watchRestart = watchRestart,
        continueEpisode = continueEpisode,
        canSubscribe = canSubscribe,
        hiddenActions = hiddenActions,
        onWatchSelected = onWatchSelected,
        onLibraryToggle = onLibraryToggle,
        onFavoriteToggle = onFavoriteToggle,
        onSubscriptionsSelected = onSubscriptionsSelected,
        onDetailsSelected = onDetailsSelected,
        onEpisodesSelected = onEpisodesSelected,
        onTrailersSelected = onTrailersSelected,
        onSimilarSelected = onSimilarSelected,
        onViewingOrderSelected = onViewingOrderSelected,
        onScreenshotsSelected = onScreenshotsSelected,
        onRatingSelected = onRatingSelected,
        onCollectionsSelected = onCollectionsSelected,
        onCommentsSelected = onCommentsSelected,
        onReviewsSelected = onReviewsSelected,
        onBloggerVideosSelected = onBloggerVideosSelected,
        onRandomAnimeSelected = onRandomAnimeSelected,
        isRandomAnimeLoading = isRandomAnimeLoading,
    )

    // Главные действия — крупными пилюлями («Любимое» — одним сердечком). Во втором ряду сначала
    // пилюли с текстом («Серии», «Подписки»), затем круглые иконки с подписью при фокусе.
    val primaryButtons = buttons.withIndex().filter { it.value.action in PrimaryDetailsActions }
    val secondRowButtons = buttons.withIndex()
        .filterNot { it.value.action in PrimaryDetailsActions }
        .sortedBy { it.value.action !in LabeledDetailsActions }
    val initialFocusedAction = buttons.firstOrNull()?.action ?: DetailsButtonAction.WATCH
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var focusedAction by rememberSaveable { mutableStateOf(initialFocusedAction) }
    fun focusedButtonIndex(): Int = buttons.indexOfFirst { it.action == focusedAction }.takeIf { it >= 0 } ?: 0

    val currentFocusedIndex = focusedButtonIndex().coerceIn(0, buttons.lastIndex)
    val focusRequesters = remember(buttons.map { it.action }) {
        List(buttons.size) { index ->
            if (index == 0) firstFocusRequester else FocusRequester()
        }
    }
    val requestFocusedButton: () -> Unit = {
        val targetIndex = focusedButtonIndex().coerceIn(0, buttons.lastIndex)
        scope.launch {
            focusRequesters.getOrNull(targetIndex)?.let { requestFocusUntilTimeout(it) }
        }
    }

    LaunchedEffect(buttons.size) {
        if (focusOnResume) requestFocusedButton()
    }
    LaunchedEffect(restoreFocusRequest) {
        if (restoreFocusRequest > 0) requestFocusedButton()
    }
    DisposableEffect(lifecycleOwner, buttons.size, focusedAction, focusOnResume) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && focusOnResume) {
                requestFocusedButton()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var iconRowFocused by remember { mutableStateOf(false) }
    val hasIconButtons = secondRowButtons.any {
        it.value.action !in LabeledDetailsActions && it.value.action != DetailsButtonAction.RANDOM_ANIME
    }
    // У пилюль текст и так виден — подпись только для круглых иконок.
    val iconCaption = buttons.getOrNull(currentFocusedIndex)
        ?.takeIf {
            iconRowFocused &&
                it.action !in LabeledDetailsActions &&
                it.action != DetailsButtonAction.RANDOM_ANIME
        }
        ?.label
        .orEmpty()
    // Из нижнего ряда «вниз» ведёт прямо на чипы: поиск фокуса сам их не находит.
    val bottomDown = bottomFocusRequester?.let { Modifier.focusProperties { down = it } } ?: Modifier
    // Геометрический поиск вниз застревает в скролл-контейнере второго ряда — ведём явно на его первую кнопку.
    val primaryDown = secondRowButtons.firstOrNull()
        ?.let { first -> Modifier.focusProperties { down = focusRequesters[first.index] } }
        ?: bottomDown

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PrimaryToIconsSpacing),
    ) {
        if (primaryButtons.isNotEmpty()) {
            DetailsPrimaryButtonRow(
                primaryButtons = primaryButtons,
                hasSecondRow = secondRowButtons.isNotEmpty(),
                focusRequesters = focusRequesters,
                primaryDown = primaryDown,
                lastRowEntryFocusRequester = lastRowEntryFocusRequester,
                continueEpisode = continueEpisode,
                showContinueDubbingHint = showContinueDubbingHint,
                onWatchLongClick = onWatchLongClick,
                onFocusedActionChange = { focusedAction = it },
            )
        }

        if (secondRowButtons.isNotEmpty()) {
            DetailsSecondaryButtonRow(
                secondRowButtons = secondRowButtons,
                focusRequesters = focusRequesters,
                bottomDown = bottomDown,
                lastRowEntryFocusRequester = lastRowEntryFocusRequester,
                hasIconButtons = hasIconButtons,
                iconCaption = iconCaption,
                onIconRowFocusChanged = { iconRowFocused = it },
                onFocusedActionChange = { focusedAction = it },
            )
        }
    }
}

private val PrimaryToIconsSpacing = 10.dp
