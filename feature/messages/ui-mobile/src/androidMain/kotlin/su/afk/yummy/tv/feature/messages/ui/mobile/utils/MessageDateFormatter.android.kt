package su.afk.yummy.tv.feature.messages.ui.mobile.utils

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.util.Date

@Composable
internal actual fun Long.formatMessageDate(): String {
    val context = LocalContext.current
    val millis = this * 1_000L
    val time = DateFormat.getTimeFormat(context).format(Date(millis))
    if (DateUtils.isToday(millis)) return time
    val date = DateUtils.formatDateTime(
        context,
        millis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_NO_YEAR,
    )
    return "$date $time"
}
