package su.afk.yummy.tv.feature.catalog.ui.tv.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.model.GenrePickerMode
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filters_loading
import su.afk.yummy.tv.feature.catalog.ui.tv.view.filter.CatalogFilterHeaderRow
import su.afk.yummy.tv.feature.catalog.ui.tv.view.filter.CatalogFilterSections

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

    LaunchedEffect(Unit) {
        requestFocusUntilTimeout(initialFocusRequester)
    }

    LaunchedEffect(currentGenrePickerMode, restoreGenreButtonMode) {
        if (currentGenrePickerMode != null) {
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
            val isInclude = currentGenrePickerMode == GenrePickerMode.INCLUDE
            GenrePickerScreen(
                title = stringResource(
                    if (isInclude) Res.string.search_filter_genres else Res.string.search_filter_exclude_genres,
                ),
                selectedIds = if (isInclude) draftFilters.genres else draftFilters.excludedGenres,
                filterOptions = filterOptions,
                onGenreToggled = if (isInclude) onGenreToggled else onExcludedGenreToggled,
                backFocusRequester = genreBackFocusRequester,
                onBack = {
                    restoreGenreButtonMode = currentGenrePickerMode
                    genrePickerMode = null
                },
            )
            return@Column
        }

        CatalogFilterHeaderRow(
            initialFocusRequester = initialFocusRequester,
            resetFocusRequester = resetFocusRequester,
            closeFocusRequester = closeFocusRequester,
            downFocusRequester = includeGenresFocusRequester,
            onApply = onApply,
            onReset = onReset,
            onClose = onClose,
        )

        if (isLoadingFilterOptions) {
            Text(
                text = stringResource(Res.string.search_filters_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CatalogFilterSections(
            draftFilters = draftFilters,
            filterOptions = filterOptions,
            initialFocusRequester = initialFocusRequester,
            includeGenresFocusRequester = includeGenresFocusRequester,
            excludeGenresFocusRequester = excludeGenresFocusRequester,
            onOpenGenrePicker = { genrePickerMode = it },
            onTypeToggled = onTypeToggled,
            onStatusToggled = onStatusToggled,
            onSeasonToggled = onSeasonToggled,
            onAgeRatingToggled = onAgeRatingToggled,
            onFromYearChanged = onFromYearChanged,
            onToYearChanged = onToYearChanged,
            onSortSelected = onSortSelected,
            onSortDirectionToggled = onSortDirectionToggled,
        )
    }
}
