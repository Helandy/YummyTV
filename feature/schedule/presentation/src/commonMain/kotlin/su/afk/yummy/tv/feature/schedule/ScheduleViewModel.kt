package su.afk.yummy.tv.feature.schedule

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.contentLanguageChanges
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryAnimeIdsUseCase
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.domain.schedule.usecase.GetAnimeScheduleUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.schedule.di.ScheduleTimelineBuilder
import su.afk.yummy.tv.feature.schedule.mapper.withSelectedDay
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi

class ScheduleViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val getSchedule: GetAnimeScheduleUseCase,
    private val observeLibraryAnimeIds: ObserveLibraryAnimeIdsUseCase,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val analytics: ScheduleAnalytics,
    private val accountSettingsStore: YaniAccountSettingsStore,
    private val timelineBuilder: ScheduleTimelineBuilder,
) : BaseViewModel<ScheduleState.State, ScheduleState.Event, ScheduleState.Effect>() {

    override fun createInitialState() = ScheduleState.State()

    private var loadJob: Job? = null
    private var libraryAnimeIds: Set<Int> = emptySet()

    init {
        analytics.eventScreenOpened()
        observeLibraryAnimeIds()
            .onEach { ids ->
                libraryAnimeIds = ids
                if (currentState.onlyInLibrary && currentState.days.isNotEmpty()) {
                    setState {
                        copy(
                            tvSchedule = days.buildTimeline(
                                selectedEpochDay = tvSchedule.selectedEpochDay,
                                onlyInLibrary = true,
                            ),
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
        loadSchedule()
        accountSettingsStore.contentLanguageChanges()
            .onEach { loadSchedule() }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: ScheduleState.Event) {
        when (event) {
            ScheduleState.Event.BackSelected -> nav.back()

            is ScheduleState.Event.AnimeSelected -> {
                val animeName = currentState.days.asSequence()
                    .flatMap { it.items.asSequence() }
                    .firstOrNull { it.animeId == event.animeId }
                    ?.title
                analytics.eventAnimeSelected(event.animeId, animeName)
                nav.navigate(detailsNavigator.getDetailsDest(event.animeId))
            }

            is ScheduleState.Event.DateSelected -> {
                analytics.eventDateSelected(event.epochDay)
                setState {
                    copy(tvSchedule = tvSchedule.withSelectedDay(event.epochDay))
                }
            }

            ScheduleState.Event.InLibraryFilterToggled -> {
                val enabled = !currentState.onlyInLibrary
                analytics.eventLibraryFilterToggled(enabled)
                setState {
                    copy(
                        onlyInLibrary = enabled,
                        tvSchedule = days.buildTimeline(
                            selectedEpochDay = tvSchedule.selectedEpochDay,
                            onlyInLibrary = enabled,
                        ),
                    )
                }
            }

            ScheduleState.Event.RetrySelected -> {
                analytics.eventRetry()
                loadSchedule()
            }

            ScheduleState.Event.RefreshRequested -> {
                if (loadJob?.isActive != true) {
                    loadSchedule(keepVisible = true)
                }
            }
        }
    }

    private fun loadSchedule(keepVisible: Boolean = false) {
        loadJob?.cancel()
        val hasVisible = keepVisible && currentState.days.isNotEmpty()
        setState {
            copy(
                isLoading = !hasVisible,
                isRefreshing = hasVisible,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val rows = getSchedule().toImmutableList()
                ensureActive()
                setState {
                    copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        days = rows,
                        tvSchedule = rows.buildTimeline(
                            selectedEpochDay = tvSchedule.selectedEpochDay,
                            onlyInLibrary = onlyInLibrary,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                analytics.eventLoadError(e)
                setState {
                    copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = if (hasVisible) null else UiText.Failure(e),
                    )
                }
            }
        }
    }

    private fun List<AnimeScheduleDay>.buildTimeline(
        selectedEpochDay: Long?,
        onlyInLibrary: Boolean,
    ): ScheduleTimelineUi = timelineBuilder.build(
        this,
        selectedEpochDay,
        libraryAnimeIds.takeIf { onlyInLibrary },
    )
}
