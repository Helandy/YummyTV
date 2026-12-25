package su.afk.yummy.tv.feature.messages.ui.mobile.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun MessagesScreenLifecycleEffect(
    onStarted: () -> Unit,
    onStopped: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnStarted by rememberUpdatedState(onStarted)
    val currentOnStopped by rememberUpdatedState(onStopped)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> currentOnStarted()
                Lifecycle.Event.ON_STOP -> currentOnStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            currentOnStarted()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            currentOnStopped()
        }
    }
}
