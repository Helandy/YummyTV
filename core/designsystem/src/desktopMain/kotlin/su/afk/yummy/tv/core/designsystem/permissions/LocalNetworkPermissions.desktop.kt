package su.afk.yummy.tv.core.designsystem.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Stable
actual class LocalNetworkPermissionGateState internal constructor(
    private val onGranted: () -> Unit,
) {
    actual val step: LocalNetworkPermissionStep = LocalNetworkPermissionStep.Idle
    actual fun start() {
        onGranted()
    }
    actual fun confirm() {
        onGranted()
    }
    actual fun dismiss() = Unit
    actual fun openSettings() = Unit
    actual fun recheck() = Unit
}

@Composable
actual fun rememberLocalNetworkPermissionGate(
    onGranted: () -> Unit,
    onDenied: () -> Unit,
): LocalNetworkPermissionGateState {
    val currentOnGranted by rememberUpdatedState(onGranted)
    return remember {
        LocalNetworkPermissionGateState(onGranted = { currentOnGranted() })
    }
}

@Composable
actual fun rememberMissingLocalNetworkPermissionNames(): () -> String = { "" }
