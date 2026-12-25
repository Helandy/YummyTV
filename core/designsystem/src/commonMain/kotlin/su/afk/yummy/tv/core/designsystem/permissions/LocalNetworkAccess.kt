package su.afk.yummy.tv.core.designsystem.permissions

import androidx.compose.runtime.Composable

/**
 * Возвращает действие «запросить доступ к локальной сети»: показывает системный диалог, если разрешения
 * ещё нет, и ничего не делает, если оно есть.
 */
@Composable
expect fun rememberLocalNetworkAccessRequest(): () -> Unit
