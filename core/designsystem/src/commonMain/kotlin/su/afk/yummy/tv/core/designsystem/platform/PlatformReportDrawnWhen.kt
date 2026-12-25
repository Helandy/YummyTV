package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformReportDrawnWhen(predicate: () -> Boolean)
