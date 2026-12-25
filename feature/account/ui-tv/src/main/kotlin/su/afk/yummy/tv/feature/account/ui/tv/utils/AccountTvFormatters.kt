package su.afk.yummy.tv.feature.account.ui.tv.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.account.model.UserListWatchStat
import su.afk.yummy.tv.domain.account.model.UserProfileSex
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserSocialCounts
import su.afk.yummy.tv.domain.account.model.UserStats
import su.afk.yummy.tv.domain.account.model.UserWatchTypeStat
import su.afk.yummy.tv.domain.account.model.ratingsByValue
import su.afk.yummy.tv.feature.account.presentation.R
import java.util.Locale
import su.afk.yummy.tv.core.utils.formatting.formatLocalizedDateTimeSeconds
import su.afk.yummy.tv.core.utils.formatting.formatLocalizedShortDateSeconds
import su.afk.yummy.tv.feature.account.ui.common.android.utils.fallbackProfileColors
import su.afk.yummy.tv.feature.account.ui.common.android.utils.listProfileColor
import su.afk.yummy.tv.feature.account.ui.common.android.utils.profileRatingColor
import su.afk.yummy.tv.feature.account.ui.common.android.utils.watchSlices
import su.afk.yummy.tv.feature.account.ui.common.android.model.ProfileStatSlice

@Composable
internal fun UserProfileSummary.watchStatSlices(): List<ProfileStatSlice> =
    watchSlices().map { slice ->
        ProfileStatSlice(
            title = slice.shortName,
            value = slice.seconds,
            color = slice.color,
        )
    }

internal fun UserStats.listDurationSlices(): List<ProfileStatSlice> =
    lists
        .filter { it.seconds > 0L }
        .sortedByDescending { it.seconds }
        .mapIndexed { index, item ->
            ProfileStatSlice(
                title = item.title,
                value = item.seconds,
                color = item.listProfileColor(index),
            )
        }

internal fun UserStats.ratingCountSlices(): List<ProfileStatSlice> {
    val byRating = ratingsByValue
    return (10 downTo 1).map { rating ->
        ProfileStatSlice(
            title = rating.toString(),
            value = (byRating[rating]?.count ?: 0).toLong(),
            color = rating.profileRatingColor(),
        )
    }
}
