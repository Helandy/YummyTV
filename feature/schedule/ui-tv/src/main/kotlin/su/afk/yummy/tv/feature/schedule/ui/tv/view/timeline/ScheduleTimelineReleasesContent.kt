package su.afk.yummy.tv.feature.schedule.ui.tv.view.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi
import su.afk.yummy.tv.feature.schedule.resources.Res
import su.afk.yummy.tv.feature.schedule.resources.schedule_filter_in_library_empty
import su.afk.yummy.tv.feature.schedule.resources.schedule_filter_show_all
import su.afk.yummy.tv.feature.schedule.ui.tv.view.ScheduleReleaseRow
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ScheduleTimelineReleasesContent(
    schedule: ScheduleTimelineUi,
    listState: LazyListState,
    listFocusRequester: FocusRequester,
    releaseRestoreFocusRequester: FocusRequester,
    selectedChipFocusRequester: FocusRequester,
    filterChipFocusRequester: FocusRequester,
    emptyResetFocusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    releaseFocusRequesters: Map<String, FocusRequester>,
    savedReleaseKey: String?,
    onResetInLibraryFilter: () -> Unit,
    onEnterList: () -> Unit,
    onReleaseFocused: (String, Int) -> Unit,
    onReleaseClicked: (String, Int, Int) -> Unit,
) {
    val selectedGroup = schedule.selectedGroup
    if (selectedGroup == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    mainMenuFocusRequester?.let { left = it }
                    up = filterChipFocusRequester
                },
            contentAlignment = Alignment.Center,
        ) {
            TvStateMessage(
                title = stringResource(Res.string.schedule_filter_in_library_empty),
                icon = Icons.Filled.DateRange,
                retryLabel = stringResource(Res.string.schedule_filter_show_all),
                onRetry = onResetInLibraryFilter,
                retryFocusRequester = emptyResetFocusRequester,
                fillMaxSize = false,
            )
        }
        return
    }

    val zone = ZoneId.of(schedule.zoneId)
    val now = Instant.ofEpochMilli(schedule.nowMillis).atZone(zone)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(listFocusRequester)
            .tvFocusRestorer(
                fallback = releaseRestoreFocusRequester,
                enabled = selectedGroup.items.isNotEmpty(),
            )
            .focusProperties {
                mainMenuFocusRequester?.let { left = it }
                up = selectedChipFocusRequester
                onEnter = { onEnterList() }
            },
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(
            selectedGroup.items,
            key = { _, release -> release.focusKey },
        ) { index, release ->
            val releaseKey = release.focusKey
            ScheduleReleaseRow(
                release = release,
                now = now,
                zone = zone,
                focusRequester = releaseFocusRequesters.getValue(releaseKey),
                leftFocusRequester = mainMenuFocusRequester,
                upFocusRequester = if (index == 0) selectedChipFocusRequester else null,
                selected = releaseKey == savedReleaseKey,
                onFocused = { onReleaseFocused(releaseKey, index) },
                onClick = { onReleaseClicked(releaseKey, index, release.item.animeId) },
            )
        }
    }
}
