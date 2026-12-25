package su.afk.yummy.tv.feature.account.ui.common.android.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_mobile_heatmap_duration_hours_minutes
import su.afk.yummy.tv.feature.account.resources.account_mobile_heatmap_duration_minutes
import su.afk.yummy.tv.feature.account.resources.account_mobile_heatmap_episodes
import su.afk.yummy.tv.feature.account.resources.account_mobile_heatmap_no_watches
import su.afk.yummy.tv.feature.account.resources.account_profile_duration_hours
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell

/** Полное описание дня одной строкой — для озвучки ячейки (TalkBack). */
@Composable
fun WatchHistoryCell.detailsLabel(): String {
    val parts = buildList {
        add(dayLabel())
        if (!hasWatches) {
            add(stringResource(Res.string.account_mobile_heatmap_no_watches))
        } else {
            durationLabel()?.let(::add)
            episodesLabel()?.let(::add)
        }
    }
    return parts.joinToString(separator = ", ")
}

val WatchHistoryCell.hasWatches: Boolean
    get() = durationSeconds > 0L || episodeCount > 0

/** «18 окт.» — заголовок блока выбранного дня. */
expect fun WatchHistoryCell.dayTitle(): String

/** «воскресенье» — подпись под датой. */
expect fun WatchHistoryCell.weekdayName(): String

/** Короткие подписи дней недели («пн», «вт», …) в порядке колонок календаря текущей локали. */
expect fun currentLocaleWeekdayLabels(): List<String>

internal expect fun WatchHistoryCell.dayLabel(): String

/** «1 ч 20 мин», «21 мин»; null для дня без времени просмотра. */
@Composable
fun WatchHistoryCell.durationLabel(): String? =
    durationSeconds.takeIf { it > 0L }?.watchDurationLabel()

/** «7 серий»; null для дня без серий. */
@Composable
fun WatchHistoryCell.episodesLabel(): String? =
    episodeCount.takeIf { it > 0 }?.let {
        pluralStringResource(Res.plurals.account_mobile_heatmap_episodes, it, it)
    }

@Composable
private fun Long.watchDurationLabel(): String {
    val totalMinutes = (this / SECONDS_IN_MINUTE).coerceAtLeast(1L)
    val hours = totalMinutes / MINUTES_IN_HOUR
    val minutes = totalMinutes % MINUTES_IN_HOUR
    return when {
        hours == 0L -> stringResource(Res.string.account_mobile_heatmap_duration_minutes, minutes)
        minutes == 0L -> stringResource(Res.string.account_profile_duration_hours, hours)
        else -> stringResource(Res.string.account_mobile_heatmap_duration_hours_minutes, hours, minutes)
    }
}

private const val SECONDS_IN_MINUTE = 60L
private const val MINUTES_IN_HOUR = 60L
