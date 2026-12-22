package su.afk.yummy.tv.feature.account.profileedit.utils

import kotlin.time.Instant

internal fun Long.toIsoDate(): String = if (this <= 0L) {
    ""
} else {
    Instant.fromEpochSeconds(this).toString().substringBefore('T')
}
