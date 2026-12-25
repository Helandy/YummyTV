package su.afk.yummy.tv.data.schedule.utils

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

// Системные часы могут сместиться назад, такая запись требует повторного запроса.
internal fun isScheduleFresh(age: Duration): Boolean = age >= Duration.ZERO && age < 1.hours
