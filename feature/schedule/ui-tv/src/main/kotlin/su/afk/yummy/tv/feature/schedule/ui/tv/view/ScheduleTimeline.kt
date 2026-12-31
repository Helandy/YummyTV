package su.afk.yummy.tv.feature.schedule.ui.tv.view

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyListKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.feature.schedule.ScheduleState
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi
import su.afk.yummy.tv.feature.schedule.ui.tv.view.timeline.ScheduleTimelineFocusEffects
import su.afk.yummy.tv.feature.schedule.ui.tv.view.timeline.ScheduleTimelineReleasesContent

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ScheduleTimeline(
    schedule: ScheduleTimelineUi,
    onlyInLibrary: Boolean,
    requestInitialFocus: Boolean,
    onInitialFocusHandled: () -> Unit,
    onEvent: (ScheduleState.Event) -> Unit,
) {
    val selectedGroup = schedule.selectedGroup
    val filterChipFocusRequester = remember { FocusRequester() }
    val emptyResetFocusRequester = remember { FocusRequester() }
    val listFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val dayKeys = schedule.dayGroups.map { it.epochDay }
    val dateChipFocusRequesters = remember(dayKeys) { dayKeys.associateWith { FocusRequester() } }
    val selectedChipFocusRequester = schedule.selectedEpochDay
        ?.let(dateChipFocusRequesters::get)
        ?: filterChipFocusRequester
    val releaseKeys = selectedGroup?.items.orEmpty().map { it.focusKey }
    val focusRestoreState = rememberTvLazyFocusRestoreState<String>(schedule.selectedEpochDay, onlyInLibrary)
    val releaseFocusRequesters = remember(schedule.selectedEpochDay, releaseKeys) {
        releaseKeys.associateWith { FocusRequester() }
    }
    val firstReleaseFocusRequester = releaseKeys.firstOrNull()?.let(releaseFocusRequesters::get)
    val contentDownFocusRequester = when {
        firstReleaseFocusRequester != null -> firstReleaseFocusRequester
        selectedGroup == null -> emptyResetFocusRequester
        else -> selectedChipFocusRequester
    }
    val releaseRestoreFocusRequester = focusRestoreState.savedKey
        ?.let(releaseFocusRequesters::get)
        ?: contentDownFocusRequester
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }
    var pendingRestoreFocusKey by remember(schedule.selectedEpochDay) { mutableStateOf<String?>(null) }
    var focusFilterOnReset by remember { mutableStateOf(false) }

    fun launchReleaseFocusRestore() {
        pendingRestoreFocusKey = focusRestoreState.savedKey
        restoreFocusJob = launchTvLazyListKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = releaseKeys,
            listState = listState,
            itemFocusRequesters = releaseFocusRequesters,
            fallbackFocusRequester = releaseRestoreFocusRequester,
            onRestoreFinished = { pendingRestoreFocusKey = null },
        )
    }

    // Предпочтительный фокус — сам выбранный чип даты, а не группа-строка: запрос фокуса на группе
    // повторяется скаффолдом и при повторе уходит на первый дочерний элемент (чип фильтра).
    val preferredContentFocusRequester = if (selectedGroup == null || focusRestoreState.savedKey == null) {
        selectedChipFocusRequester
    } else {
        listFocusRequester
    }

    ScheduleTimelineFocusEffects(
        selectedEpochDay = schedule.selectedEpochDay,
        releaseKeys = releaseKeys,
        hasSelectedGroup = selectedGroup != null,
        hasSavedReleaseKey = focusRestoreState.savedKey != null,
        onlyInLibrary = onlyInLibrary,
        focusFilterOnReset = focusFilterOnReset,
        onFilterResetFocused = { focusFilterOnReset = false },
        requestInitialFocus = requestInitialFocus,
        onInitialFocusHandled = onInitialFocusHandled,
        selectedChipFocusRequester = selectedChipFocusRequester,
        preferredContentFocusRequester = preferredContentFocusRequester,
        onResumePrepareRestore = { pendingRestoreFocusKey = focusRestoreState.savedKey },
        onLaunchReleaseFocusRestore = ::launchReleaseFocusRestore,
        onCancelRestoreJob = { restoreFocusJob?.cancel() },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusProperties {
                onEnter = {
                    if (selectedGroup == null || focusRestoreState.savedKey == null) {
                        runCatching { selectedChipFocusRequester.requestFocus() }
                    } else {
                        launchReleaseFocusRestore()
                    }
                }
            }
            .focusGroup()
            .padding(
                start = TvScreenPadding.Horizontal,
                end = TvScreenPadding.Horizontal,
                top = 18.dp,
                bottom = TvScreenPadding.Vertical,
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties {
                    down = contentDownFocusRequester
                    mainMenuFocusRequester?.let { left = it }
                    onEnter = { runCatching { selectedChipFocusRequester.requestFocus() } }
                }
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScheduleLibraryFilterChip(
                selected = onlyInLibrary,
                focusRequester = filterChipFocusRequester,
                leftFocusRequester = mainMenuFocusRequester,
                downFocusRequester = contentDownFocusRequester,
                onClick = { onEvent(ScheduleState.Event.InLibraryFilterToggled) },
            )
            if (schedule.dayGroups.isNotEmpty()) {
                ScheduleDateChips(
                    groups = schedule.dayGroups,
                    selectedEpochDay = schedule.selectedEpochDay,
                    chipFocusRequesters = dateChipFocusRequesters,
                    downFocusRequester = contentDownFocusRequester,
                    leftFocusRequester = filterChipFocusRequester,
                    onSelected = { onEvent(ScheduleState.Event.DateSelected(it)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        ScheduleTimelineReleasesContent(
            schedule = schedule,
            listState = listState,
            listFocusRequester = listFocusRequester,
            releaseRestoreFocusRequester = releaseRestoreFocusRequester,
            selectedChipFocusRequester = selectedChipFocusRequester,
            filterChipFocusRequester = filterChipFocusRequester,
            emptyResetFocusRequester = emptyResetFocusRequester,
            mainMenuFocusRequester = mainMenuFocusRequester,
            releaseFocusRequesters = releaseFocusRequesters,
            savedReleaseKey = focusRestoreState.savedKey,
            onResetInLibraryFilter = {
                focusFilterOnReset = true
                onEvent(ScheduleState.Event.InLibraryFilterToggled)
            },
            onEnterList = ::launchReleaseFocusRestore,
            onReleaseFocused = { releaseKey, index ->
                val restoreKey = pendingRestoreFocusKey
                if (restoreKey == null || restoreKey == releaseKey) {
                    focusRestoreState.onItemFocused(releaseKey, index)
                    if (restoreKey == releaseKey) pendingRestoreFocusKey = null
                }
            },
            onReleaseClicked = { releaseKey, index, animeId ->
                focusRestoreState.onItemFocused(releaseKey, index)
                onEvent(ScheduleState.Event.AnimeSelected(animeId))
            },
        )
    }
}
