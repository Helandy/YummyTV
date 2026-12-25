package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import su.afk.yummy.tv.core.utils.formatting.formatLocalizedDateSeconds
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserStats
import su.afk.yummy.tv.domain.account.model.ratingsByValue
import su.afk.yummy.tv.feature.account.ui.common.android.model.ProfileStatSlice
import su.afk.yummy.tv.feature.account.ui.common.android.utils.listProfileColor
import su.afk.yummy.tv.feature.account.ui.common.android.utils.profileRatingColor
import su.afk.yummy.tv.feature.account.ui.common.android.utils.watchSlices

internal fun Long.formatUserListDate(): String =
    if (this <= 0L) "" else formatLocalizedDateSeconds()

@Composable
internal fun UserProfileSummary.watchStatSlices(): PersistentList<ProfileStatSlice> =
    watchSlices().map { slice ->
        ProfileStatSlice(
            title = slice.shortName,
            value = slice.seconds,
            color = slice.color,
        )
    }.toPersistentList()

internal fun UserStats.listDurationSlices(): PersistentList<ProfileStatSlice> =
    lists
        .filter { it.seconds > 0L }
        .sortedByDescending { it.seconds }
        .mapIndexed { index, item ->
            ProfileStatSlice(
                title = item.title,
                value = item.seconds,
                color = item.listProfileColor(index),
            )
        }.toPersistentList()

internal fun UserStats.ratingCountSlices(): PersistentList<ProfileStatSlice> {
    val byRating = ratingsByValue
    return (10 downTo 1).map { rating ->
        ProfileStatSlice(
            title = rating.toString(),
            value = (byRating[rating]?.count ?: 0).toLong(),
            color = rating.profileRatingColor(),
        )
    }.toPersistentList()
}
