package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_empty
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_error
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_label
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_more
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

/** Шаг прокрутки списка изменений одним нажатием DPAD. */
private const val DPAD_SCROLL_STEP_PX = 120

/** Стандартная ширина AlertDialog (до 560dp) мала для списка изменений на ТВ. */
private const val DIALOG_WIDTH_FRACTION = 0.8f
private val DIALOG_MAX_WIDTH = 960.dp

/**
 * Диалог «Что нового» на ТВ. Список изменений прокручивается DPAD, пока в нём фокус; упёршись в
 * край, нажатие отдаётся обычному поиску фокуса — так из начала списка можно подняться к «Закрыть»
 * в шапке. Внизу доступна подгрузка следующей страницы или повтор запроса.
 */
@Composable
internal fun ReleaseNotesTvDialog(
    status: ReleaseNotesStatus,
    onRetry: () -> Unit,
    onMore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val listFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    val hasItems = status is ReleaseNotesStatus.Loaded && status.items.isNotEmpty()
    LaunchedEffect(hasItems, (status as? ReleaseNotesStatus.Loaded)?.items?.size) {
        runCatching { if (hasItems) listFocusRequester.requestFocus() else closeFocusRequester.requestFocus() }
    }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(DIALOG_WIDTH_FRACTION)
            .widthIn(max = DIALOG_MAX_WIDTH),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_release_notes_label),
                    modifier = Modifier.weight(1f),
                )
                TvDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(closeFocusRequester),
                ) {
                    Text(androidStringResource(CoreR.string.common_close))
                }
            }
        },
        text = {
            when (status) {
                ReleaseNotesStatus.Idle, ReleaseNotesStatus.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YummyLoadingIndicator(color = MaterialTheme.colorScheme.primary)
                }

                ReleaseNotesStatus.Error -> ReleaseNotesTvMessage(
                    stringResource(Res.string.settings_release_notes_error),
                )

                is ReleaseNotesStatus.Loaded -> if (status.items.isEmpty()) {
                    ReleaseNotesTvMessage(stringResource(Res.string.settings_release_notes_empty))
                } else {
                    ReleaseNotesTvList(status = status, focusRequester = listFocusRequester)
                }
            }
        },
        buttons = if (status == ReleaseNotesStatus.Error) {
            {
                TvDialogButton(onClick = onRetry) {
                    Text(androidStringResource(CoreR.string.common_retry))
                }
            }
        } else if (status is ReleaseNotesStatus.Loaded && status.nextPage != null) {
            {
                TvDialogButton(
                    onClick = onMore,
                    modifier = Modifier.testTag("release_notes_more"),
                ) {
                    val label = when {
                        status.loadingMore -> androidStringResource(CoreR.string.common_loading)
                        status.loadMoreFailed -> androidStringResource(CoreR.string.common_retry)
                        else -> stringResource(Res.string.settings_release_notes_more)
                    }
                    Text(label)
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun ReleaseNotesTvList(
    status: ReleaseNotesStatus.Loaded,
    focusRequester: FocusRequester,
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
            .border(
                width = 2.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = shape,
            )
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val delta = when (event.key) {
                    Key.DirectionDown -> DPAD_SCROLL_STEP_PX
                    Key.DirectionUp -> -DPAD_SCROLL_STEP_PX
                    else -> return@onPreviewKeyEvent false
                }
                val target = (scrollState.value + delta).coerceIn(0, scrollState.maxValue)
                if (target == scrollState.value) return@onPreviewKeyEvent false
                scope.launch { scrollState.animateScrollTo(target) }
                true
            }
            .focusable()
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        status.items.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            }
            ReleaseNoteTvItem(item)
        }
    }
}

@Composable
private fun ReleaseNotesTvMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@TvScreenPreview
@Composable
private fun ReleaseNotesTvDialogErrorPreview() = ScreenPreviewTheme {
    ReleaseNotesTvDialog(
        status = ReleaseNotesStatus.Error,
        onRetry = {},
        onMore = {},
        onDismiss = {},
    )
}
