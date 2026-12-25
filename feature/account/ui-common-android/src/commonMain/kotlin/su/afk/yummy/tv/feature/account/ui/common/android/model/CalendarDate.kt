package su.afk.yummy.tv.feature.account.ui.common.android.model

import androidx.compose.runtime.Immutable

/**
 * Дата календаря активности без зависимости от `java.time`.
 * [month] — 1..12, [dayOfMonth] — 1..31, [dayOfWeekIso] — 1 (пн) .. 7 (вс).
 */
@Immutable
data class CalendarDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val dayOfWeekIso: Int,
    val epochDay: Long,
)
