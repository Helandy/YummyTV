package su.afk.yummy.tv.feature.account.ui.mobile.account.model

import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.collections.immutable.PersistentList
import su.afk.yummy.tv.feature.account.ui.common.android.model.ProfileStatSlice

internal data class AccountMobileProfileStatsPageModel(
    val title: String,
    val icon: ImageVector,
    val slices: PersistentList<ProfileStatSlice>,
    val valueType: AccountMobileProfileStatsValueType,
    val legendColumns: Int = 2,
    val chartType: AccountMobileProfileStatsChartType = AccountMobileProfileStatsChartType.DONUT,
)
