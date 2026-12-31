package su.afk.yummy.tv.feature.details.ui.tv.details.view.body

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.details.details.DetailsState

@Composable
internal fun DetailsBodyLifecycleEffects(
    listState: LazyListState,
    animeId: Int,
    scope: CoroutineScope,
    getLastFocusTarget: () -> String?,
    getRestoreTarget: () -> String?,
    onSaveRestoreTarget: (String?) -> Unit,
    onScrollSaved: (index: Int, offset: Int) -> Unit,
    onRestoringFocusFinished: () -> Unit,
    requesterFor: (String) -> FocusRequester,
    onEvent: (DetailsState.Event) -> Unit,
) {
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onScrollSaved(index, offset) }
    }

    LaunchedEffect(listState, animeId) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 }
            .distinctUntilChanged()
            .collect { scrolled ->
                if (scrolled) onEvent(DetailsState.Event.CollectionsSectionVisible)
            }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                // Цель фиксируется на паузе: после пересоздания экрана система сама ставит фокус
                // на первую карточку и успела бы затереть lastFocusTarget до возврата.
                Lifecycle.Event.ON_PAUSE -> onSaveRestoreTarget(getLastFocusTarget())
                Lifecycle.Event.ON_RESUME -> getRestoreTarget()?.let { key ->
                    scope.launch {
                        requestFocusUntilTimeout(requesterFor(key))
                        // Прокрутку за фокусом глушим ещё пару кадров: позиция уже восстановлена.
                        repeat(3) { withFrameNanos { } }
                        onRestoringFocusFinished()
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberRestoringBringIntoViewSpec(isRestoringFocusState: State<Boolean>): BringIntoViewSpec {
    val defaultSpec = LocalBringIntoViewSpec.current
    return remember(defaultSpec) {
        object : BringIntoViewSpec {
            override val scrollAnimationSpec = defaultSpec.scrollAnimationSpec
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ) = if (isRestoringFocusState.value) {
                0f
            } else {
                defaultSpec.calculateScrollDistance(offset, size, containerSize)
            }
        }
    }
}

internal fun isDetailsHeroSubTarget(
    target: String?,
    hintKey: String,
): Boolean = target == hintKey ||
    target?.startsWith("chips:") == true ||
    target?.startsWith("description:") == true
