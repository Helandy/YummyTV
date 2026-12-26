package su.afk.yummy.tv.core.designsystem.mobile

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_changed_mind
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_decline
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_enable
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_explanation
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_ok
import su.afk.yummy.tv.core.designsystem.ui.resources.notification_permission_settings_reminder

@Composable
actual fun rememberNotificationPermissionGranted(refreshKey: Any?): Boolean {
    var granted by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                val isAllowed = status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional ||
                    status == UNAuthorizationStatusEphemeral
                dispatch_async(dispatch_get_main_queue()) {
                    granted = isAllowed
                }
            }
    }
    return granted
}

@Composable
actual fun rememberNotificationPermissionGate(
    runActionWhenDenied: Boolean,
): NotificationPermissionGateState {
    val granted = rememberNotificationPermissionGranted()
    val grantedRef = remember { mutableStateOf(granted) }
    grantedRef.value = granted
    return remember(runActionWhenDenied) {
        NotificationPermissionGateState(
            needsPermission = { !grantedRef.value },
            runActionWhenDenied = runActionWhenDenied,
        )
    }
}

@Composable
actual fun NotificationPermissionGateHost(
    state: NotificationPermissionGateState,
    permissionWasRequested: Boolean,
    onPermissionRequested: () -> Unit,
    explanation: String?,
) {
    val dialog = state.visibleDialog ?: return

    fun requestSystemPermission() {
        state.hideDialogForPermissionRequest()
        onPermissionRequested()
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            if (status == UNAuthorizationStatusDenied) {
                dispatch_async(dispatch_get_main_queue()) {
                    NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { url ->
                        UIApplication.sharedApplication.openURL(url)
                    }
                    state.complete()
                }
            } else {
                val options = UNAuthorizationOptionAlert or
                    UNAuthorizationOptionSound or
                    UNAuthorizationOptionBadge
                center.requestAuthorizationWithOptions(options) { _, _ ->
                    dispatch_async(dispatch_get_main_queue()) {
                        state.complete()
                    }
                }
            }
        }
    }

    when (dialog) {
        NotificationPermissionDialog.Explanation -> {
            AlertDialog(
                onDismissRequest = { state.showReminder() },
                text = {
                    Text(explanation ?: stringResource(Res.string.notification_permission_explanation))
                },
                confirmButton = {
                    TextButton(onClick = ::requestSystemPermission) {
                        Text(stringResource(Res.string.notification_permission_enable))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { state.showReminder() }) {
                        Text(stringResource(Res.string.notification_permission_decline))
                    }
                },
            )
        }

        NotificationPermissionDialog.Reminder -> {
            AlertDialog(
                onDismissRequest = { state.complete() },
                text = {
                    Text(stringResource(Res.string.notification_permission_settings_reminder))
                },
                confirmButton = {
                    TextButton(onClick = { state.complete() }) {
                        Text(stringResource(Res.string.notification_permission_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = ::requestSystemPermission) {
                        Text(stringResource(Res.string.notification_permission_changed_mind))
                    }
                },
            )
        }
    }
}
