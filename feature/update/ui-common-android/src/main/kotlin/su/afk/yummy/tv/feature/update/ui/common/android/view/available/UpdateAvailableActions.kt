package su.afk.yummy.tv.feature.update.ui.common.android.view.available

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.components.ReleaseNotesMarkdown
import su.afk.yummy.tv.core.designsystem.dialog.TvDialogActionsFlow
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.feature.update.UpdateState
import su.afk.yummy.tv.feature.update.ui.common.android.R

@Composable
internal fun ColumnScope.UpdateChangelogBox(
    changelog: String,
    maxHeight: Dp,
) {
    val scrollState = rememberScrollState()
    val changelogFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var changelogFocused by remember { mutableStateOf(false) }

    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.update_changelog_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .heightIn(min = 80.dp, max = maxHeight)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
            )
            .border(
                width = if (changelogFocused) 2.dp else 1.dp,
                color = if (changelogFocused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(8.dp),
            )
            .focusRequester(changelogFocus)
            .onFocusChanged { changelogFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val delta = when (event.key) {
                    Key.DirectionDown -> 72
                    Key.DirectionUp -> -72
                    else -> return@onPreviewKeyEvent false
                }
                val target = (scrollState.value + delta).coerceIn(0, scrollState.maxValue)
                if (target == scrollState.value) return@onPreviewKeyEvent false
                scope.launch { scrollState.animateScrollTo(target) }
                true
            }
            .focusable()
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        ReleaseNotesMarkdown(
            markdown = changelog,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState),
        )
    }
}

@Composable
internal fun UpdateAvailableActions(
    status: UpdateState.State.Status.Available,
    isTelevision: Boolean,
    closeFocus: FocusRequester,
    updateFocus: FocusRequester,
    onEvent: (UpdateState.Event) -> Unit,
) {
    val installLabel = stringResource(if (status.ready) R.string.update_install_ready else R.string.update_install)
    if (isTelevision) {
        TvDialogActionsFlow {
            if (!status.required) {
                TvDialogButton(
                    onClick = { onEvent(UpdateState.Event.Dismiss) },
                    modifier = Modifier
                        .widthIn(min = 160.dp)
                        .focusRequester(closeFocus),
                ) {
                    Text(text = stringResource(R.string.update_later))
                }
            }
            TvDialogButton(
                onClick = { onEvent(UpdateState.Event.ConfirmUpdate(status.apkUrl)) },
                modifier = Modifier
                    .widthIn(min = 160.dp)
                    .testTag("update_confirm")
                    .focusRequester(updateFocus),
            ) {
                Text(text = installLabel)
            }
        }
        return
    }

    val updateInteractionSource = remember { MutableInteractionSource() }
    val updateFocused by updateInteractionSource.collectIsFocusedAsState()
    val buttonShape = RoundedCornerShape(8.dp)
    val updateButtonFilled = !isTelevision || updateFocused
    val updateButtonBackground =
        if (updateButtonFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val updateButtonContentColor =
        if (updateButtonFilled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!status.required) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(closeFocus)
                    .background(MaterialTheme.colorScheme.surfaceVariant, buttonShape)
                    .tvFocusableClick(
                        onClick = { onEvent(UpdateState.Event.Dismiss) },
                        shape = buttonShape,
                        focusedScale = 1f,
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.update_later),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .testTag("update_confirm")
                .focusRequester(updateFocus)
                .background(updateButtonBackground, buttonShape)
                .tvFocusableClick(
                    onClick = { onEvent(UpdateState.Event.ConfirmUpdate(status.apkUrl)) },
                    shape = buttonShape,
                    interactionSource = updateInteractionSource,
                    focusedScale = 1f,
                )
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = installLabel,
                color = updateButtonContentColor,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
