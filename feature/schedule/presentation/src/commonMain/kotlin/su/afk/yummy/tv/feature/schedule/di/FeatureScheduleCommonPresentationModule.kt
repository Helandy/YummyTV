package su.afk.yummy.tv.feature.schedule.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.feature.details.IDetailsNavigator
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
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val timelineBuilder = getOrNull<ScheduleTimelineBuilder>()
            ?: ScheduleTimelineBuilder { _, _, _ -> ScheduleTimelineUi() }
        ScheduleViewModel(
            errorHandler = get(),
            retryStorage = get(),
            getSchedule = get(),
            observeLibraryAnimeIds = get(),
            back = nav::back,
            openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            analytics = get(),
            accountSettingsStore = get(),
            timeline = timelineBuilder::build,
        )
    }
}
