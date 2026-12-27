package su.afk.yummy.tv.feature.schedule.di

import org.koin.dsl.module
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.feature.schedule.ScheduleAnalytics
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi

fun interface ScheduleTimelineBuilder {
    fun build(
        days: List<AnimeScheduleDay>,
        selectedEpochDay: Long?,
        allowedAnimeIds: Set<Int>?,
    ): ScheduleTimelineUi
}

val featureScheduleCommonPresentationModule = module {
    factory { ScheduleAnalytics(tracker = get()) }
    factory {
        ScheduleViewModel(
            errorHandler = get(),
            retryStorage = get(),
            getSchedule = get(),
            observeLibraryAnimeIds = get(),
            nav = get(),
            detailsNavigator = get(),
            analytics = get(),
            accountSettingsStore = get(),
            timelineBuilder = get(),
        )
    }
}
