package su.afk.yummy.tv.core.designsystem.mobile

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import su.afk.yummy.tv.core.designsystem.R

/**
 * Диалоги объяснения и напоминания вокруг системного запроса разрешения на уведомления.
 *
 * @param permissionWasRequested системный запрос уже показывали: если Android больше не даёт
 *   спросить повторно, ведём в настройки приложения. Хранится в preferences, читает ViewModel.
 * @param onPermissionRequested показан системный запрос — экран сообщает ViewModel, та сохраняет.
 */
@Composable
fun NotificationPermissionGateHost(
    state: NotificationPermissionGateState,
    permissionWasRequested: Boolean,
    onPermissionRequested: () -> Unit,
    @StringRes explanationRes: Int,
) {
    NotificationPermissionGateHost(
        state = state,
        permissionWasRequested = permissionWasRequested,
        onPermissionRequested = onPermissionRequested,
        explanation = stringResource(explanationRes),
    )
}

@Composable
actual fun NotificationPermissionGateHost(
    state: NotificationPermissionGateState,
    permissionWasRequested: Boolean,
    onPermissionRequested: () -> Unit,
    explanation: String?,
) {
    val resolvedExplanation = explanation ?: stringResource(R.string.notification_permission_explanation)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        state.complete()
    }

    fun requestPermissionOrOpenSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        state.hideDialogForPermissionRequest()
        val canRequestAgain = activity?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(
                it,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        } ?: true

        if (permissionWasRequested && !canRequestAgain) {
            try {
                context.openNotificationSettings()
            } finally {
                state.complete()
            }
        } else {
            onPermissionRequested()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    when (state.visibleDialog) {
        NotificationPermissionDialog.Explanation -> MobileAlertDialog(
            onDismissRequest = state::complete,
            confirmText = stringResource(R.string.notification_permission_enable),
            onConfirm = ::requestPermissionOrOpenSettings,
            dismissText = stringResource(R.string.notification_permission_decline),
            onDismiss = state::showReminder,
            content = {
                Text(resolvedExplanation)
            },
        )

        NotificationPermissionDialog.Reminder -> MobileAlertDialog(
            onDismissRequest = state::complete,
            confirmText = stringResource(R.string.notification_permission_changed_mind),
            onConfirm = ::requestPermissionOrOpenSettings,
            dismissText = stringResource(R.string.notification_permission_ok),
            onDismiss = state::complete,
            content = {
                Text(stringResource(R.string.notification_permission_settings_reminder))
            },
        )

        null -> Unit
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openNotificationSettings() {
    val notificationSettingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
    try {
        startActivity(notificationSettingsIntent)
    } catch (_: ActivityNotFoundException) {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ),
        )
    }
}
