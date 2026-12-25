package su.afk.yummy.tv.feature.account.ui.mobile.userprofile.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

internal data class UserProfileListFilterUi(
    val label: String,
    val count: Int?,
    val color: Color,
    val icon: ImageVector,
)
