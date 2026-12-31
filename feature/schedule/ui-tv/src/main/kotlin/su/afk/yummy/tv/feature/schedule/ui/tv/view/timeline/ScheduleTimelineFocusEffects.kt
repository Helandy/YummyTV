package su.afk.yummy.tv.feature.schedule.ui.tv.view.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester

@Composable
internal fun ScheduleTimelineFocusEffects(
    selectedEpochDay: Long?,
    releaseKeys: List<String>,
    hasSelectedGroup: Boolean,
    hasSavedReleaseKey: Boolean,
    onlyInLibrary: Boolean,
    focusFilterOnReset: Boolean,
    onFilterResetFocused: () -> Unit,
    requestInitialFocus: Boolean,
    onInitialFocusHandled: () -> Unit,
    selectedChipFocusRequester: FocusRequester,
    preferredContentFocusRequester: FocusRequester,
    onResumePrepareRestore: () -> Unit,
    onLaunchReleaseFocusRestore: () -> Unit,
    onCancelRestoreJob: () -> Unit,
) {
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var restoreFocusRequestToken by remember { mutableIntStateOf(0) }
    var handledRestoreFocusRequestToken by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { onCancelRestoreJob() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onResumePrepareRestore()
                restoreFocusRequestToken += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(selectedEpochDay, releaseKeys, restoreFocusRequestToken) {
        if (restoreFocusRequestToken != handledRestoreFocusRequestToken) {
            handledRestoreFocusRequestToken = restoreFocusRequestToken
            if (!hasSelectedGroup || !hasSavedReleaseKey) {
                runCatching { selectedChipFocusRequester.requestFocus() }
            } else {
                onLaunchReleaseFocusRestore()
            }
        }
    }

    LaunchedEffect(onlyInLibrary, hasSelectedGroup) {
        if (focusFilterOnReset && !onlyInLibrary && hasSelectedGroup) {
            onFilterResetFocused()
            requestFocusUntilTimeout(selectedChipFocusRequester)
        }
    }

    LaunchedEffect(requestInitialFocus, selectedChipFocusRequester) {
        if (!requestInitialFocus) return@LaunchedEffect
        requestFocusUntilTimeout(selectedChipFocusRequester)
        onInitialFocusHandled()
    }

    DisposableEffect(preferredContentFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredContentFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }
}
