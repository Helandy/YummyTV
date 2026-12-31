package su.afk.yummy.tv.feature.details.ui.tv.details.view.bar

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.model.settings.DetailsButtonAction
import su.afk.yummy.tv.feature.details.ui.tv.details.model.ButtonData
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsIconButton
import su.afk.yummy.tv.feature.details.ui.tv.details.view.DetailsLabeledChipButton

private val IconButtonSpacing = 14.dp
private val IconRowFocusPadding = 8.dp
private val IconRowBottomFocusPadding = 4.dp

@Composable
internal fun DetailsSecondaryButtonRow(
    secondRowButtons: List<IndexedValue<ButtonData>>,
    focusRequesters: List<FocusRequester>,
    bottomDown: Modifier,
    lastRowEntryFocusRequester: FocusRequester,
    hasIconButtons: Boolean,
    iconCaption: String,
    onIconRowFocusChanged: (Boolean) -> Unit,
    onFocusedActionChange: (DetailsButtonAction) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onIconRowFocusChanged(it.hasFocus) }
                .horizontalScroll(rememberScrollState())
                // Снизу хватает меньшего запаса: увеличенная кнопка выступает всего на пару dp.
                .padding(
                    start = IconRowFocusPadding,
                    end = IconRowFocusPadding,
                    top = IconRowFocusPadding,
                    bottom = IconRowBottomFocusPadding,
                ),
            horizontalArrangement = Arrangement.spacedBy(IconButtonSpacing),
        ) {
            secondRowButtons.forEach { (index, button) ->
                key(button.action) {
                    val onClick = {
                        onFocusedActionChange(button.action)
                        button.onClick()
                    }
                    val focusModifier = bottomDown
                        .focusRequester(focusRequesters[index])
                        .then(
                            if (index == secondRowButtons.first().index) {
                                Modifier.focusRequester(lastRowEntryFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { if (it.isFocused) onFocusedActionChange(button.action) }
                    if (button.action in LabeledDetailsActions) {
                        DetailsLabeledChipButton(button = button, onClick = onClick, modifier = focusModifier)
                    } else {
                        DetailsIconButton(button = button, onClick = onClick, modifier = focusModifier)
                    }
                }
            }
        }
        // Кубику подпись не нужна: место под ней оставляем только для остальных круглых иконок.
        if (hasIconButtons) {
            Text(
                text = iconCaption,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Высота держится и без подписи, чтобы ряд не прыгал при уходе фокуса.
                minLines = 1,
                modifier = Modifier.padding(start = IconRowFocusPadding),
            )
        }
    }
}
