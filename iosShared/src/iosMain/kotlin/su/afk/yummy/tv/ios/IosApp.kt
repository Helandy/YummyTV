package su.afk.yummy.tv.ios

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.emptyFlow
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.designsystem.theme.toColorScheme
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleItem
import su.afk.yummy.tv.feature.schedule.ScheduleState
import su.afk.yummy.tv.feature.schedule.model.ScheduleDayUi
import su.afk.yummy.tv.feature.schedule.model.ScheduleReleaseUi
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi
import su.afk.yummy.tv.feature.schedule.ui.mobile.ScheduleMobileScreen
import su.afk.yummy.tv.ios.di.iosMainArchitectureModules

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosApp() {
    val koinApp = remember {
        koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            koinApp.close()
        }
    }

    val initialState = remember { previewScheduleState() }
    var state by remember { mutableStateOf(initialState) }

    MaterialTheme(
        colorScheme = AppTheme.entries.first().toColorScheme(darkTheme = isSystemInDarkTheme()),
    ) {
        ScheduleMobileScreen(
            state = state,
            effect = emptyFlow(),
            onEvent = { event ->
                when (event) {
                    is ScheduleState.Event.DateSelected -> {
                        state = state.copy(
                            tvSchedule = state.tvSchedule.copy(selectedEpochDay = event.epochDay),
                        )
                    }
                    ScheduleState.Event.InLibraryFilterToggled -> {
                        state = state.copy(onlyInLibrary = !state.onlyInLibrary)
                    }
                    else -> Unit
                }
            },
        )
    }
}

private fun previewScheduleState(): ScheduleState.State {
    val baseEpochSeconds = 1_798_120_800L
    val day0 = baseEpochSeconds / 86_400L
    val day1 = day0 + 1L
    val itemsToday = listOf(
        ScheduleReleaseUi(
            item = AnimeScheduleItem(
                animeId = 101,
                title = "Подземелье вкусностей",
                poster = null,
                nextDateEpochSeconds = baseEpochSeconds + 3_600L,
                airedEpisodes = 11,
                totalEpisodes = 24,
            ),
            epochSeconds = baseEpochSeconds - 1_800L,
            episode = 11,
            aired = true,
        ),
        ScheduleReleaseUi(
            item = AnimeScheduleItem(
                animeId = 102,
                title = "Провожающая в последний путь Фрирен",
                poster = null,
                nextDateEpochSeconds = baseEpochSeconds + 7_200L,
                airedEpisodes = 15,
                totalEpisodes = 28,
            ),
            epochSeconds = baseEpochSeconds + 7_200L,
            episode = 16,
            aired = false,
        ),
        ScheduleReleaseUi(
            item = AnimeScheduleItem(
                animeId = 103,
                title = "Дандадан",
                poster = null,
                nextDateEpochSeconds = baseEpochSeconds + 14_400L,
                airedEpisodes = 7,
                totalEpisodes = 12,
            ),
            epochSeconds = baseEpochSeconds + 14_400L,
            episode = 8,
            aired = false,
        ),
    )
    val itemsTomorrow = listOf(
        ScheduleReleaseUi(
            item = AnimeScheduleItem(
                animeId = 201,
                title = "Монолог фармацевта",
                poster = null,
                nextDateEpochSeconds = baseEpochSeconds + 90_000L,
                airedEpisodes = 20,
                totalEpisodes = 24,
            ),
            epochSeconds = baseEpochSeconds + 90_000L,
            episode = 21,
            aired = false,
        ),
    )
    return ScheduleState.State(
        isLoading = false,
        tvSchedule = ScheduleTimelineUi(
            zoneId = "Europe/Moscow",
            nowMillis = baseEpochSeconds * 1000L,
            dayGroups = listOf(
                ScheduleDayUi(epochDay = day0, dayOfMonth = 24, weekdayLabel = "Чт", items = itemsToday, isToday = true),
                ScheduleDayUi(epochDay = day1, dayOfMonth = 25, weekdayLabel = "Пт", items = itemsTomorrow),
            ),
            selectedEpochDay = day0,
        ),
    )
}
