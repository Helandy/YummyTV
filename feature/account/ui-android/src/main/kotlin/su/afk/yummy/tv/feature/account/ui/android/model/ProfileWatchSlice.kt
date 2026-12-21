package su.afk.yummy.tv.feature.account.ui.android.model

import androidx.compose.ui.graphics.Color

data class ProfileWatchSlice(
    val title: String,
    val shortName: String,
    val seconds: Long,
    val color: Color,
)
