package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberNotificationPermissionGranted(refreshKey: Any?): Boolean = true

@Composable
actual fun rememberNotificationPermissionGate(runActionWhenDenied: Boolean): NotificationPermissionGateState =
    remember(runActionWhenDenied) {
        NotificationPermissionGateState(
            needsPermission = { false },
            runActionWhenDenied = runActionWhenDenied,
        )
    }

@Composable
actual fun NotificationPermissionGateHost(
    state: NotificationPermissionGateState,
    permissionWasRequested: Boolean,
    onPermissionRequested: () -> Unit,
    explanation: String?,
) = Unit
