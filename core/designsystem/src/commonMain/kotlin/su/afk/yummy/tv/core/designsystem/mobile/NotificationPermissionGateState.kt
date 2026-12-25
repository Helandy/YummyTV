package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class NotificationPermissionDialog {
    Explanation,
    Reminder,
}

@Stable
class NotificationPermissionGateState internal constructor(
    private val needsPermission: () -> Boolean,
    private val runActionWhenDenied: Boolean,
) {
    private var pendingAction: (() -> Unit)? = null

    private var dialog by mutableStateOf<NotificationPermissionDialog?>(null)

    internal val visibleDialog: NotificationPermissionDialog?
        get() = dialog

    operator fun invoke(action: () -> Unit) {
        if (!needsPermission()) {
            action()
            return
        }
        if (pendingAction != null) return

        pendingAction = action
        dialog = NotificationPermissionDialog.Explanation
    }

    internal fun showReminder() {
        dialog = NotificationPermissionDialog.Reminder
    }

    internal fun hideDialogForPermissionRequest() {
        dialog = null
    }

    internal fun complete() {
        dialog = null
        val action = pendingAction
        pendingAction = null
        if (runActionWhenDenied || !needsPermission()) action?.invoke()
    }
}

@Composable
expect fun rememberNotificationPermissionGranted(refreshKey: Any? = Unit): Boolean

@Composable
expect fun rememberNotificationPermissionGate(
    runActionWhenDenied: Boolean = true,
): NotificationPermissionGateState

@Composable
expect fun NotificationPermissionGateHost(
    state: NotificationPermissionGateState,
    permissionWasRequested: Boolean,
    onPermissionRequested: () -> Unit,
    explanation: String? = null,
)
