package su.afk.yummy.tv.feature.schedule.ui.tv.view

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.schedule.ui.tv.*
import su.afk.yummy.tv.feature.schedule.model.ScheduleRemainingLabels
import su.afk.yummy.tv.feature.schedule.resources.Res
import su.afk.yummy.tv.feature.schedule.resources.schedule_day_few
import su.afk.yummy.tv.feature.schedule.resources.schedule_day_many
import su.afk.yummy.tv.feature.schedule.resources.schedule_day_one
import su.afk.yummy.tv.feature.schedule.resources.schedule_hour_few
import su.afk.yummy.tv.feature.schedule.resources.schedule_hour_many
import su.afk.yummy.tv.feature.schedule.resources.schedule_hour_one
import su.afk.yummy.tv.feature.schedule.resources.schedule_less_than_minute
import su.afk.yummy.tv.feature.schedule.resources.schedule_minute_few
import su.afk.yummy.tv.feature.schedule.resources.schedule_minute_many
import su.afk.yummy.tv.feature.schedule.resources.schedule_minute_one
@Composable
internal fun scheduleRemainingLabels(): ScheduleRemainingLabels =
    ScheduleRemainingLabels(
        dayOne = stringResource(Res.string.schedule_day_one),
        dayFew = stringResource(Res.string.schedule_day_few),
        dayMany = stringResource(Res.string.schedule_day_many),
        hourOne = stringResource(Res.string.schedule_hour_one),
        hourFew = stringResource(Res.string.schedule_hour_few),
        hourMany = stringResource(Res.string.schedule_hour_many),
        minuteOne = stringResource(Res.string.schedule_minute_one),
        minuteFew = stringResource(Res.string.schedule_minute_few),
        minuteMany = stringResource(Res.string.schedule_minute_many),
        lessThanMinute = stringResource(Res.string.schedule_less_than_minute),
    )
