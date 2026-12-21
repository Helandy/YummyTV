package su.afk.yummy.tv.feature.catalog.ui.tv.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.model.GenrePickerMode
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age
import su.afk.yummy.tv.feature.catalog.resources.search_filter_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genre_screen_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_open_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_open_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status
import su.afk.yummy.tv.feature.catalog.resources.search_filter_type
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_from
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_to
import su.afk.yummy.tv.feature.catalog.resources.search_filters
import su.afk.yummy.tv.feature.catalog.resources.search_filters_apply
import su.afk.yummy.tv.feature.catalog.resources.search_filters_loading
import su.afk.yummy.tv.feature.catalog.resources.search_filters_reset
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.ageOptions
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.label
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.seasonOptions
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.statusOptions

@Composable
internal fun FilterPanel(
    draftFilters: SearchFilters,
    filterOptions: SearchFilterOptions,
    isLoadingFilterOptions: Boolean,
    initialFocusRequester: FocusRequester,
    onClose: () -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onGenreToggled: (String) -> Unit,
    onExcludedGenreToggled: (String) -> Unit,
    onTypeToggled: (String) -> Unit,
    onStatusToggled: (String) -> Unit,
    onSeasonToggled: (String) -> Unit,
    onAgeRatingToggled: (Int) -> Unit,
    onFromYearChanged: (Int?) -> Unit,
    onToYearChanged: (Int?) -> Unit,
    onSortSelected: (SearchSort) -> Unit,
    onSortDirectionToggled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var genrePickerMode by remember { mutableStateOf<GenrePickerMode?>(null) }
    var restoreGenreButtonMode by remember { mutableStateOf<GenrePickerMode?>(null) }
    val currentGenrePickerMode = genrePickerMode
    val includeGenresFocusRequester = remember { FocusRequester() }
    val excludeGenresFocusRequester = remember { FocusRequester() }
    val genreBackFocusRequester = remember { FocusRequester() }
    val resetFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    val firstSortFocusRequester = remember { FocusRequester() }
    val lastSortFocusRequester = remember { FocusRequester() }
    val fromYearFocusRequester = remember { FocusRequester() }
    val toYearFocusRequester = remember { FocusRequester() }
    val firstTypeFocusRequester = remember { FocusRequester() }
    val firstStatusFocusRequester = remember { FocusRequester() }
    val firstSeasonFocusRequester = remember { FocusRequester() }
    val firstAgeFocusRequester = remember { FocusRequester() }
    // Под сортировкой идут типы, а если их нет, то статусы
    val belowSortFocusRequester = if (filterOptions.types.isNotEmpty()) {
        firstTypeFocusRequester
    } else {
        firstStatusFocusRequester
    }
    val aboveStatusFocusRequester = if (filterOptions.types.isNotEmpty()) {
        firstTypeFocusRequester
    } else {
        lastSortFocusRequester
    }

    LaunchedEffect(Unit) {
        requestFocusUntilTimeout(initialFocusRequester)
    }

    LaunchedEffect(currentGenrePickerMode, restoreGenreButtonMode) {
        val pickerMode = currentGenrePickerMode
        if (pickerMode != null) {
            runCatching { genreBackFocusRequester.requestFocus() }
            return@LaunchedEffect
        }

        when (restoreGenreButtonMode) {
            GenrePickerMode.INCLUDE -> runCatching { includeGenresFocusRequester.requestFocus() }
            GenrePickerMode.EXCLUDE -> runCatching { excludeGenresFocusRequester.requestFocus() }
            null -> Unit
        }
        restoreGenreButtonMode = null
    }

    fun handleBack() {
        if (currentGenrePickerMode != null) {
            restoreGenreButtonMode = currentGenrePickerMode
            genrePickerMode = null
        } else {
            onClose()
        }
    }

    // Key.Back — только через BackHandler (он зарегистрирован позже, чем у скаффолда, и
    // перехватывает первым). Пойманный в onPreviewKeyEvent Back при predictive back отдаёт
    // KeyUp системе, и BackHandler скаффолда следом раскрывает главное меню.
    BackHandler { handleBack() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 920.dp)
            .padding(horizontal = TvScreenPadding.Horizontal, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp),
            )
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f))
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .verticalScroll(rememberScrollState())
            .onPreviewKeyEvent { event ->
                if (event.key != Key.Escape) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) handleBack()
                true
            }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (currentGenrePickerMode != null) {
            GenrePickerScreen(
                title = when (currentGenrePickerMode) {
                    GenrePickerMode.INCLUDE -> stringResource(Res.string.search_filter_genres)
                    GenrePickerMode.EXCLUDE -> stringResource(Res.string.search_filter_exclude_genres)
                },
                selectedIds = when (currentGenrePickerMode) {
                    GenrePickerMode.INCLUDE -> draftFilters.genres
                    GenrePickerMode.EXCLUDE -> draftFilters.excludedGenres
                },
                filterOptions = filterOptions,
                onGenreToggled = when (currentGenrePickerMode) {
                    GenrePickerMode.INCLUDE -> onGenreToggled
                    GenrePickerMode.EXCLUDE -> onExcludedGenreToggled
                },
                backFocusRequester = genreBackFocusRequester,
                onBack = {
                    restoreGenreButtonMode = currentGenrePickerMode
                    genrePickerMode = null
                },
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.search_filters),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectableRow(
                    label = stringResource(Res.string.search_filters_apply),
                    selected = true,
                    onClick = onApply,
                    modifier = Modifier
                        .focusRequester(initialFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            left = FocusRequester.Cancel
                            right = resetFocusRequester
                            down = includeGenresFocusRequester
                        },
                )
                SelectableRow(
                    label = stringResource(Res.string.search_filters_reset),
                    selected = false,
                    onClick = onReset,
                    modifier = Modifier
                        .focusRequester(resetFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            left = initialFocusRequester
                            right = closeFocusRequester
                            down = includeGenresFocusRequester
                        },
                )
                SelectableRow(
                    label = androidStringResource(CoreR.string.common_close),
                    selected = false,
                    onClick = onClose,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            left = resetFocusRequester
                            right = FocusRequester.Cancel
                            down = includeGenresFocusRequester
                        },
                )
            }
        }

        if (isLoadingFilterOptions) {
            Text(
                text = stringResource(Res.string.search_filters_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FilterSection(title = stringResource(Res.string.search_filter_genre_screen_title)) {
            ChipFlow {
                SelectableRow(
                    label = stringResource(
                        Res.string.search_filter_open_genres,
                        draftFilters.genres.size
                    ),
                    selected = draftFilters.genres.isNotEmpty(),
                    leadingIcon = Icons.Filled.Sell,
                    onClick = { genrePickerMode = GenrePickerMode.INCLUDE },
                    modifier = Modifier
                        .focusRequester(includeGenresFocusRequester)
                        .focusProperties {
                            up = initialFocusRequester
                            down = firstSortFocusRequester
                            right = excludeGenresFocusRequester
                        },
                )
                SelectableRow(
                    label = stringResource(
                        Res.string.search_filter_open_exclude_genres,
                        draftFilters.excludedGenres.size,
                    ),
                    selected = draftFilters.excludedGenres.isNotEmpty(),
                    leadingIcon = Icons.Filled.Block,
                    onClick = { genrePickerMode = GenrePickerMode.EXCLUDE },
                    modifier = Modifier
                        .focusRequester(excludeGenresFocusRequester)
                        .focusProperties {
                            up = initialFocusRequester
                            down = firstSortFocusRequester
                            left = includeGenresFocusRequester
                        },
                )
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_sort)) {
            ChipFlow {
                SearchSort.options.forEachIndexed { index, sort ->
                    val selected = draftFilters.sort == sort
                    SortRow(
                        label = sort.label(),
                        selected = selected,
                        reversed = (draftFilters.sortForward != sort.defaultForward).takeIf { selected },
                        onClick = { if (selected) onSortDirectionToggled() else onSortSelected(sort) },
                        modifier = Modifier
                            .then(
                                when (index) {
                                    0 -> Modifier.focusRequester(firstSortFocusRequester)
                                    SearchSort.options.lastIndex -> Modifier.focusRequester(lastSortFocusRequester)
                                    else -> Modifier
                                },
                            )
                            .focusProperties {
                                up = includeGenresFocusRequester
                                down = belowSortFocusRequester
                            },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_type)) {
            ChipFlow {
                filterOptions.types.forEachIndexed { index, type ->
                    SelectableRow(
                        label = type.title,
                        selected = type.id in draftFilters.types,
                        onClick = { onTypeToggled(type.id) },
                        modifier = Modifier
                            .then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstTypeFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .focusProperties {
                                up = lastSortFocusRequester
                                down = firstStatusFocusRequester
                            },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_status)) {
            ChipFlow {
                statusOptions().forEachIndexed { index, option ->
                    SelectableRow(
                        label = option.label,
                        selected = option.value in draftFilters.statuses,
                        onClick = { onStatusToggled(option.value) },
                        modifier = Modifier
                            .then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstStatusFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .focusProperties {
                                up = aboveStatusFocusRequester
                                down = firstAgeFocusRequester
                            },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_age)) {
            ChipFlow {
                ageOptions().forEachIndexed { index, option ->
                    SelectableRow(
                        label = option.label,
                        selected = option.value in draftFilters.ageRatings,
                        onClick = { onAgeRatingToggled(option.value) },
                        modifier = Modifier
                            .then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstAgeFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .focusProperties {
                                up = firstStatusFocusRequester
                                down = firstSeasonFocusRequester
                            },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_season)) {
            ChipFlow {
                seasonOptions().forEachIndexed { index, option ->
                    SelectableRow(
                        label = option.label,
                        selected = option.value in draftFilters.seasons,
                        onClick = { onSeasonToggled(option.value) },
                        modifier = Modifier
                            .then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstSeasonFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .focusProperties {
                                up = firstAgeFocusRequester
                                down = fromYearFocusRequester
                            },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_year)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                YearField(
                    label = stringResource(Res.string.search_filter_year_from),
                    value = draftFilters.fromYear,
                    onValueChanged = onFromYearChanged,
                    focusRequester = fromYearFocusRequester,
                    upFocusRequester = firstSeasonFocusRequester,
                    rightFocusRequester = toYearFocusRequester,
                    modifier = Modifier.weight(1f),
                )
                YearField(
                    label = stringResource(Res.string.search_filter_year_to),
                    value = draftFilters.toYear,
                    onValueChanged = onToYearChanged,
                    focusRequester = toYearFocusRequester,
                    upFocusRequester = firstSeasonFocusRequester,
                    leftFocusRequester = fromYearFocusRequester,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
