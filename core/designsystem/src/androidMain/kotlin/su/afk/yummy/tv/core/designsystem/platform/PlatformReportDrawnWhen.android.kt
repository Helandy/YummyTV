package su.afk.yummy.tv.core.designsystem.platform

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable

@Composable
actual fun PlatformReportDrawnWhen(predicate: () -> Boolean) {
    ReportDrawnWhen(predicate)
}
