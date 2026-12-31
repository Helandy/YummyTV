package su.afk.yummy.tv.feature.schedule.ui.mobile.utils

import java.time.Instant
import java.time.ZoneId

internal actual fun formatScheduleTime(
    epochSeconds: Long,
    zoneId: String,
): String {
    val zoned = Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.of(zoneId))
    return "%02d:%02d".format(zoned.hour, zoned.minute)
}
