package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.motion.YummyMotion
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.localTopOf
import su.afk.yummy.tv.feature.details.ui.tv.details.view.hero.DetailsHeroPosterColumn
import su.afk.yummy.tv.feature.details.ui.tv.details.view.hero.DetailsHeroTitleRow
import su.afk.yummy.tv.feature.details.ui.tv.details.view.hero.splitHeroDescription

@Composable
internal fun DetailsHero(
    details: AnimeDetails,
    hasScreenshots: Boolean,
    modifier: Modifier = Modifier,
    downFocusRequester: FocusRequester,
    isInLibrary: Boolean,
    isFavorite: Boolean,
    libraryList: UserAnimeList?,
    userRating: Int?,
    videosState: VideosUiState,
    isWatchLoading: Boolean,
    showContinueDubbingHint: Boolean,
    watchProgress: DetailsWatchProgressIndex,
    canSubscribe: Boolean,
    restoreButtonFocusRequest: Int,
    hiddenActions: Set<DetailsButtonAction>,
    focusOnResume: Boolean,
    showSectionsHint: Boolean,
    onSectionsHintDismissed: () -> Unit,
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
    onGenreSelected: (Int) -> Unit,
    onStudioSelected: (id: Int, url: String?) -> Unit,
    onDirectorSelected: (Int) -> Unit,
    chipFocusModifier: @Composable (index: Int) -> Modifier,
    chipsEntryFocusRequester: FocusRequester?,
    barLastRowFocusRequester: FocusRequester,
    hintFocusRequester: FocusRequester,
    onHintFocused: (Boolean) -> Unit,
    minHeight: Dp,
    descriptionFocusModifier: Modifier,
    descriptionTailFocusModifier: Modifier,
    showChips: Boolean = true,
    showDescription: Boolean = true,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val infoAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = YummyMotion.Long),
        label = "heroInfoAlpha",
    )
    val infoShift by animateFloatAsState(
        targetValue = if (appeared) 0f else 1f,
        animationSpec = tween(durationMillis = YummyMotion.Long),
        label = "heroInfoShift",
    )
    val posterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = YummyMotion.Long,
            delayMillis = HERO_POSTER_APPEAR_DELAY_MILLIS,
        ),
        label = "heroPosterAlpha",
    )
    val density = LocalDensity.current
    val infoShiftPx = with(density) { HERO_APPEAR_SHIFT.toPx() }

    // Высота хиро — минимум: если контент (длинное название, чипы, подсказка) не влезает, хиро растёт,
    // а не наезжает на описание.
    // Позиции — в координатах самого хиро, а не экрана: при прокрутке ленты они не меняются. Экранные
    // уходили в минус, когда верх описания скрывался за кромкой, и прокрутка к хвосту описания
    // переключалась на весь хиро — лента качалась вверх-вниз. NaN — ещё не измерено.
    val heroCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    var descriptionTop by remember { mutableFloatStateOf(Float.NaN) }
    Box(
        modifier = modifier
            // Родитель получает onGloballyPositioned раньше детей — к их колбэкам координаты хиро уже есть.
            .onGloballyPositioned { heroCoordinates.value = it }
            // Фокус на описании поднимает ленту так, чтобы оно уместилось вместе с продолжением под постером;
            // для остального хиро (кнопки, чипы) подгоняется весь блок.
            .tvWholeItemBringIntoView(rectOverride = { localRect, size ->
                if (size != IntSize.Zero && !descriptionTop.isNaN() && localRect.top >= descriptionTop - 40f) {
                    Rect(0f, localRect.top, size.width.toFloat(), size.height.toFloat())
                } else {
                    null
                }
            })
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Box(modifier = Modifier.matchParentSize()) { HeroBackdrop(details) }

        val isCompactHeight = minHeight < 560.dp
        val verticalPadding = if (isCompactHeight) 20.dp else 32.dp
        val rowSpacing = if (isCompactHeight) 22.dp else 28.dp
        val columnSpacing = if (isCompactHeight) 8.dp else 12.dp
        val titleFontSize = if (isCompactHeight) 34.sp else 40.sp
        val titleTailFontSize = if (isCompactHeight) 22.sp else 26.sp
        val posterWidth = if (isCompactHeight) HERO_POSTER_WIDTH_COMPACT else HERO_POSTER_WIDTH

        val description = if (showDescription) details.description.trim() else ""
        val textMeasurer = rememberTextMeasurer()
        val descriptionStyle = MaterialTheme.typography.bodyLarge
        var descriptionExpanded by rememberSaveable { mutableStateOf(false) }
        var tailOverflows by remember { mutableStateOf(false) }
        var posterBottom by remember { mutableFloatStateOf(Float.NaN) }
        var headSize by remember { mutableStateOf(IntSize.Zero) }
        val paddingPx = with(density) { DetailsDescriptionPadding.toPx() }
        // Описание «обтекает» постер: сколько строк влезает рядом с ним, столько в голове,
        // остальное — под постером.
        val descriptionSplit = remember(description, descriptionStyle, headSize, posterBottom, descriptionTop) {
            splitHeroDescription(
                description = description,
                textMeasurer = textMeasurer,
                descriptionStyle = descriptionStyle,
                headSize = headSize,
                posterBottom = posterBottom,
                descriptionTop = descriptionTop,
                paddingPx = paddingPx,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = verticalPadding,
                    // С остатком описания снизу блок кончается текстом: большой отступ до «Видео» не нужен.
                    bottom = if (descriptionSplit.tail.isNotEmpty()) 8.dp else verticalPadding,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = infoAlpha
                            translationY = infoShift * infoShiftPx
                        },
                    verticalArrangement = Arrangement.spacedBy(columnSpacing),
                ) {
                    DetailsHeroTitleRow(
                        title = details.title,
                        userRating = userRating,
                        titleFontSize = titleFontSize,
                        titleTailFontSize = titleTailFontSize,
                        downFocusRequester = downFocusRequester,
                        onInfoSelected = onInfoSelected,
                    )

                    HeroMetaRow(details)
                    HeroEpisodesRow(details)

                    DetailsButtonBar(
                        details = details,
                        hasScreenshots = hasScreenshots,
                        isInLibrary = isInLibrary,
                        isFavorite = isFavorite,
                        libraryList = libraryList,
                        videosState = videosState,
                        isWatchLoading = isWatchLoading,
                        showContinueDubbingHint = showContinueDubbingHint,
                        watchProgress = watchProgress,
                        canSubscribe = canSubscribe,
                        restoreFocusRequest = restoreButtonFocusRequest,
                        hiddenActions = hiddenActions,
                        focusOnResume = focusOnResume,
                        firstFocusRequester = downFocusRequester,
                        bottomFocusRequester = chipsEntryFocusRequester,
                        lastRowEntryFocusRequester = barLastRowFocusRequester,
                        onWatchSelected = onWatchSelected,
                        onWatchLongClick = onWatchLongClick,
                        onLibraryToggle = onLibraryToggle,
                        onFavoriteToggle = onFavoriteToggle,
                        onSubscriptionsSelected = onSubscriptionsSelected,
                        onDetailsSelected = onFullDetailsSelected,
                        onEpisodesSelected = onEpisodesSelected,
                        onTrailersSelected = onTrailersSelected,
                        onSimilarSelected = onSimilarSelected,
                        onViewingOrderSelected = onViewingOrderSelected,
                        onScreenshotsSelected = onScreenshotsSelected,
                        onRatingSelected = onRatingScreenSelected,
                        onCollectionsSelected = onCollectionsSelected,
                        onCommentsSelected = onCommentsSelected,
                        onReviewsSelected = onReviewsSelected,
                        onBloggerVideosSelected = onBloggerVideosSelected,
                        onRandomAnimeSelected = onRandomAnimeSelected,
                        isRandomAnimeLoading = isRandomAnimeLoading,
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    if (showChips) {
                        HeroChipsRow(
                            details = details,
                            onGenreSelected = onGenreSelected,
                            onStudioSelected = onStudioSelected,
                            onDirectorSelected = onDirectorSelected,
                            // Кнопка подсказки стоит справа, а чип слева: поиск фокуса вниз по геометрии её не находит.
                            chipFocusModifier = { index ->
                                chipFocusModifier(index).then(
                                    if (showSectionsHint) {
                                        Modifier.focusProperties { down = hintFocusRequester }
                                    } else {
                                        Modifier
                                    },
                                )
                            },
                        )
                    }

                    if (showSectionsHint) {
                        DetailsSectionsHint(
                            onDismiss = onSectionsHintDismissed,
                            dismissFocusModifier = Modifier
                                .focusRequester(hintFocusRequester)
                                .onFocusChanged { onHintFocused(it.isFocused) },
                        )
                    }

                    // Описание занимает свободное место под кнопками рядом с постером; по OK раскрывается.
                    if (descriptionSplit.head.isNotEmpty()) {
                        DetailsDescriptionHead(
                            text = descriptionSplit.head,
                            onToggle = { descriptionExpanded = !descriptionExpanded },
                            modifier = descriptionFocusModifier
                                .onSizeChanged { headSize = it }
                                .onGloballyPositioned { coordinates ->
                                    heroCoordinates.value?.let { descriptionTop = it.localTopOf(coordinates) }
                                },
                        )
                    }
                }

                DetailsHeroPosterColumn(
                    details = details,
                    posterWidth = posterWidth,
                    posterAlpha = posterAlpha,
                    heroCoordinatesProvider = { heroCoordinates.value },
                    onPosterBottomChanged = { posterBottom = it },
                )
            }
            if (descriptionSplit.tail.isNotEmpty()) {
                DetailsDescriptionTail(
                    text = descriptionSplit.tail,
                    expanded = descriptionExpanded,
                    overflows = tailOverflows,
                    onOverflowChanged = { tailOverflows = it },
                    onToggle = { descriptionExpanded = !descriptionExpanded },
                    // Зазор от постера: рамка фокуса с увеличением не должна его задевать.
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .then(descriptionTailFocusModifier),
                )
            }
        }
    }
}

internal val HERO_BACKDROP_BLUR = 26.dp
private val HERO_POSTER_WIDTH = 340.dp
private val HERO_POSTER_WIDTH_COMPACT = 300.dp
internal val HERO_APPEAR_SHIFT = 18.dp
internal const val HERO_POSTER_APPEAR_DELAY_MILLIS = 100
