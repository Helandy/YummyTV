package su.afk.yummy.tv.feature.account.ui.tv.utils

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.account.ui.tv.account.model.ProfileStatsValueType
import su.afk.yummy.tv.feature.account.ui.common.android.utils.toProfileHoursLabel

@Composable
internal fun ProfileStatsValueType.totalLabel(value: Long): String =
    when (this) {
        ProfileStatsValueType.DURATION -> value.toProfileHoursLabel()
        ProfileStatsValueType.COUNT -> value.toString()
    }

@Composable
internal fun ProfileStatsValueType.valueLabel(value: Long): String =
    when (this) {
        ProfileStatsValueType.DURATION -> value.toProfileHoursLabel()
        ProfileStatsValueType.COUNT -> value.toString()
    }
