package su.afk.yummy.tv.core.designsystem.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Что показывает экран поверх своего контента. Внешний вид диалогов — за платформенным UI. */
enum class LocalNetworkPermissionStep {
    /** Диалогов нет. */
    Idle,

    /** Объяснение перед системным запросом. */
    Rationale,

    /** Разрешение отклонено навсегда — остаётся только отправить в настройки приложения. */
    Blocked,
}

/**
 * Последовательность «объяснение → системный запрос → при отказе навсегда настройки».
 */
@Stable
expect class LocalNetworkPermissionGateState {
    val step: LocalNetworkPermissionStep
    fun start()
    fun confirm()
    fun dismiss()
    fun openSettings()
    fun recheck()
}

@Composable
expect fun rememberLocalNetworkPermissionGate(
    onGranted: () -> Unit,
    onDenied: () -> Unit,
): LocalNetworkPermissionGateState

@Composable
expect fun rememberMissingLocalNetworkPermissionNames(): () -> String
