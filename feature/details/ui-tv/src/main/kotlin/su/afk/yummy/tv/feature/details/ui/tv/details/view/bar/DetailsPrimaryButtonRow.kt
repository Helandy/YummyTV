package su.afk.yummy.tv.feature.details.ui.tv.details.view.bar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_continue_dubbing_hint
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ButtonData
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsPrimaryButton

private val PrimaryRowHeight = 52.dp
private val PrimaryButtonSpacing = 12.dp
private val IconEndFocusPadding = 2.dp
private const val PrimaryFocusedScale = 1.04f
private const val WatchWeight = 1.6f

@Composable
internal fun DetailsPrimaryButtonRow(
    primaryButtons: List<IndexedValue<ButtonData>>,
    hasSecondRow: Boolean,
    focusRequesters: List<FocusRequester>,
    primaryDown: Modifier,
    lastRowEntryFocusRequester: FocusRequester,
    continueEpisode: String?,
    showContinueDubbingHint: Boolean,
    onWatchLongClick: (String) -> Unit,
    onFocusedActionChange: (DetailsButtonAction) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // i = W*(s-1)/(2s): при ширине ряда W-2i и масштабе s выступ сфокусированной кнопки
        // не вылезает за край колонки.
        val focusInset = maxWidth * ((PrimaryFocusedScale - 1f) / (2f * PrimaryFocusedScale))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Справа крайняя кнопка — квадратная иконка: в фокусе она выступает всего на пару dp.
                .padding(start = focusInset, end = IconEndFocusPadding)
                .height(PrimaryRowHeight),
            horizontalArrangement = Arrangement.spacedBy(PrimaryButtonSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            primaryButtons.forEach { (index, button) ->
                key(button.action) {
                    val isWatch = button.action == DetailsButtonAction.WATCH
                    DetailsPrimaryButton(
                        button = button,
                        focusedScale = PrimaryFocusedScale,
                        onClick = {
                            onFocusedActionChange(button.action)
                            button.onClick()
                        },
                        onLongClick = continueEpisode?.takeIf { isWatch }?.let { ep -> { onWatchLongClick(ep) } },
                        hint = if (isWatch && continueEpisode != null && showContinueDubbingHint) {
                            stringResource(Res.string.details_continue_dubbing_hint)
                        } else {
                            null
                        },
                        iconOnly = button.action == DetailsButtonAction.FAVORITE,
                        modifier = Modifier
                            .then(
                                when (button.action) {
                                    DetailsButtonAction.FAVORITE -> Modifier.aspectRatio(1f)
                                    DetailsButtonAction.WATCH -> Modifier.weight(WatchWeight)
                                    else -> Modifier.weight(1f)
                                },
                            )
                            .then(primaryDown)
                            .then(if (isWatch) Modifier.testTag("watch_button") else Modifier)
                            .focusRequester(focusRequesters[index])
                            .then(
                                if (!hasSecondRow && index == primaryButtons.first().index) {
                                    Modifier.focusRequester(lastRowEntryFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .onFocusChanged { if (it.isFocused) onFocusedActionChange(button.action) },
                    )
                }
            }
        }
    }
}
