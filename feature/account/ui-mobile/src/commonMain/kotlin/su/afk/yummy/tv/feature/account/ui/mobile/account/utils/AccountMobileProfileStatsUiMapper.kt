package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.AccountMobileProfileStatsValueType
import su.afk.yummy.tv.feature.account.ui.common.android.utils.toProfileHoursLabel

@Composable
internal fun AccountMobileProfileStatsValueType.totalLabel(value: Long): String =
    when (this) {
        AccountMobileProfileStatsValueType.DURATION -> value.toProfileHoursLabel()
        AccountMobileProfileStatsValueType.COUNT -> value.toString()
    }

@Composable
internal fun AccountMobileProfileStatsValueType.valueLabel(value: Long): String =
    when (this) {
        AccountMobileProfileStatsValueType.DURATION -> value.toProfileHoursLabel()
        AccountMobileProfileStatsValueType.COUNT -> value.toString()
    }
