package su.afk.yummy.tv.feature.messages.ui.mobile.utils

import androidx.compose.runtime.Composable

/**
 * Форматирует время сообщения: сегодняшние — только время («9:24»), более старые — дата и время
 * («31.07 9:24»).
 */
@Composable
internal expect fun Long.formatMessageDate(): String
