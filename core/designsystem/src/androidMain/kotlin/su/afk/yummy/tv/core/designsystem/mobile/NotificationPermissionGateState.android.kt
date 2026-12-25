package su.afk.yummy.tv.core.designsystem.mobile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
actual fun rememberNotificationPermissionGranted(refreshKey: Any?): Boolean {
    val context = LocalContext.current
    var granted by remember(context) { mutableStateOf(context.hasNotificationPermission()) }
    LaunchedEffect(context, refreshKey) { granted = context.hasNotificationPermission() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = context.hasNotificationPermission()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return granted
}

private fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

@Composable
actual fun rememberNotificationPermissionGate(
    runActionWhenDenied: Boolean,
): NotificationPermissionGateState {
    val context = LocalContext.current
    return remember(context, runActionWhenDenied) {
        NotificationPermissionGateState(
            runActionWhenDenied = runActionWhenDenied,
            needsPermission = { !context.hasNotificationPermission() }
        )
    }
}
