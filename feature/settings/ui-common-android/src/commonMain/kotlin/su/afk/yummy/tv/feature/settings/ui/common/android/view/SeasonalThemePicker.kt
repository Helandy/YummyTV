package su.afk.yummy.tv.feature.settings.ui.common.android.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogCenter
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogItem
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogState
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_auto
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_halloween
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_new_year
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_selected
/** Открывает общий диалог выбора сезона и передаёт подтверждённый выбор в настройки. */
@Composable
fun rememberSeasonalThemePicker(
    selected: SeasonalTheme?,
    onEvent: (SettingsState.Event) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val title = stringResource(Res.string.settings_seasonal_decorations)
    val cancel = stringResource(CoreRes.string.common_cancel)
    val selectedLabel = stringResource(Res.string.settings_seasonal_selected)
    val options = mapOf(
        null to stringResource(Res.string.settings_seasonal_auto),
        SeasonalTheme.HALLOWEEN to stringResource(Res.string.settings_seasonal_halloween),
        SeasonalTheme.NEW_YEAR to stringResource(Res.string.settings_seasonal_new_year),
    )
    return {
        scope.launch {
            val items = options.map { (theme, label) ->
                ChoiceDialogItem(
                    id = theme?.name ?: "auto",
                    title = label,
                    subtitle = if (theme == selected) selectedLabel else "",
                )
            }
            val id = ChoiceDialogCenter.pick(
                title = title,
                cancelText = cancel,
                state = MutableStateFlow(ChoiceDialogState.Items(items)),
                openedByLongPress = true,
            )
            if (id != null) {
                val theme = options.keys.first { (it?.name ?: "auto") == id }
                onEvent(SettingsState.Event.SeasonalThemeSelected(theme))
            }
        }
    }
}
