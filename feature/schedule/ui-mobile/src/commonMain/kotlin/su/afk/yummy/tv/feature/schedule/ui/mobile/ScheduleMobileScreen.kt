package su.afk.yummy.tv.feature.schedule.ui.mobile

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.MobileSwipeableTabsPager
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.rememberMobileSwipeableTabsState
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.feature.schedule.ScheduleState
import su.afk.yummy.tv.feature.schedule.resources.Res
import su.afk.yummy.tv.feature.schedule.resources.schedule_filter_in_library_empty
import su.afk.yummy.tv.feature.schedule.resources.schedule_filter_show_all
import su.afk.yummy.tv.feature.schedule.resources.schedule_mobile_title
import su.afk.yummy.tv.feature.schedule.ui.mobile.view.ScheduleDayReleases
import su.afk.yummy.tv.feature.schedule.ui.mobile.view.ScheduleMobileDateChips
import su.afk.yummy.tv.feature.schedule.ui.mobile.view.ScheduleMobileLibraryFilterChip

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ScheduleMobileScreen(
    state: ScheduleState.State,
    effect: Flow<ScheduleState.Effect>,
    onEvent: (ScheduleState.Event) -> Unit,
) {
    val schedule = state.tvSchedule
    val dayGroups = schedule.dayGroups
    val selectedPage = dayGroups
        .indexOfFirst { it.epochDay == schedule.selectedEpochDay }
        .coerceAtLeast(0)
    val currentDayGroups by rememberUpdatedState(dayGroups)
    val currentSelectedEpochDay by rememberUpdatedState(schedule.selectedEpochDay)
    val tabsState = rememberMobileSwipeableTabsState(
        selectedPage = selectedPage,
        pageCount = dayGroups.size.coerceAtLeast(1),
        onPageSelected = { page ->
            val epochDay = currentDayGroups.getOrNull(page)?.epochDay
            if (epochDay != null && epochDay != currentSelectedEpochDay) {
                onEvent(ScheduleState.Event.DateSelected(epochDay))
            }
        },
    )

    LaunchedEffect(state.onlyInLibrary) {
        if (dayGroups.isNotEmpty() && tabsState.pagerState.currentPage != selectedPage) {
            tabsState.pagerState.scrollToPage(selectedPage)
        }
    }

    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.schedule_mobile_title),
                onBack = { onEvent(ScheduleState.Event.BackSelected) },
                actions = {
                    val showFilterChip = !state.isLoading &&
                        state.error == null &&
                        (dayGroups.isNotEmpty() || state.onlyInLibrary)
                    if (showFilterChip) {
                        ScheduleMobileLibraryFilterChip(
                            selected = state.onlyInLibrary,
                            onToggle = { onEvent(ScheduleState.Event.InLibraryFilterToggled) },
                        )
                    }
                },
            )
        },
        isLoading = state.isLoading,
        error = state.error?.asString()?.let { ErrorItem(title = it, message = it) },
        onRetry = { onEvent(ScheduleState.Event.RetrySelected) },
        isEmpty = !state.onlyInLibrary && dayGroups.isEmpty(),
        errorContent = state.error?.asString()?.let { message ->
            { _, retry ->
                MobileMessage(
                    title = message,
                    actionLabel = stringResource(CoreRes.string.common_retry),
                    onAction = retry,
                )
            }
        },
    ) {
        OfflineBanner(isOffline = LocalIsOffline.current)
        ScheduleMobileDateChips(
            groups = dayGroups,
            selectedEpochDay = schedule.selectedEpochDay,
            onSelected = { epochDay ->
                tabsState.selectPage(dayGroups.indexOfFirst { it.epochDay == epochDay })
            },
            transition = tabsState::tabTransition,
        )

        if (dayGroups.isEmpty()) {
            MobileMessage(
                title = stringResource(Res.string.schedule_filter_in_library_empty),
                icon = Icons.Filled.DateRange,
                actionLabel = stringResource(Res.string.schedule_filter_show_all),
                onAction = { onEvent(ScheduleState.Event.InLibraryFilterToggled) },
                modifier = Modifier.weight(1f),
            )
        } else {
            MobileSwipeableTabsPager(
                state = tabsState,
                modifier = Modifier.weight(1f),
                key = { page -> dayGroups.getOrNull(page)?.epochDay ?: page },
            ) { page ->
                val group = dayGroups.getOrNull(page) ?: return@MobileSwipeableTabsPager
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onEvent(ScheduleState.Event.RefreshRequested) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    ScheduleDayReleases(
                        group = group,
                        nowMillis = schedule.nowMillis,
                        zoneId = schedule.zoneId,
                        onAnimeSelected = { onEvent(ScheduleState.Event.AnimeSelected(it)) },
                    )
                }
            }
        }
    }
}
