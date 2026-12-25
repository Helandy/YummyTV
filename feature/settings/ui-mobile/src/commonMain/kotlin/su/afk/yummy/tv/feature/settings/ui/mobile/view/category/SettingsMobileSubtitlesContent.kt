package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.icon
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.label
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileOptionRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSliderRow
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_offset_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_size_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_style_alloha_hint
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_style_title
import su.afk.yummy.tv.feature.settings.resources.settings_tab_background
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.toSubtitlePercentText

@Composable
internal fun SettingsMobileSubtitlesContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onPickerRequested: (SettingsMobilePicker) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection(
            title = stringResource(Res.string.settings_subtitle_style_title),
            subtitle = stringResource(Res.string.settings_subtitle_style_alloha_hint),
        ) {
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_subtitle_size_title),
                valueLabel = { it.toSubtitlePercentText() },
                value = state.subtitleStyle.textSize,
                valueRange = 50..200,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.SubtitleStyleSelected(
                            state.subtitleStyle.copy(textSize = it),
                        ),
                    )
                },
            )
            SettingsMobileSliderRow(
                label = stringResource(Res.string.settings_subtitle_offset_title),
                valueLabel = { it.toSubtitlePercentText() },
                value = state.subtitleStyle.offset,
                valueRange = 0..20,
                enabled = true,
                onValueCommitted = {
                    onEvent(
                        SettingsState.Event.SubtitleStyleSelected(
                            state.subtitleStyle.copy(offset = it),
                        ),
                    )
                },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_subtitle_color_title),
                value = state.subtitleStyle.textColor.label(),
                valueColor = state.subtitleStyle.textColor.color,
                valueIcon = state.subtitleStyle.textColor.icon(),
                onClick = { onPickerRequested(SettingsMobilePicker.SUBTITLE_COLOR) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_tab_background),
                value = state.subtitleStyle.background.label(),
                valueIcon = state.subtitleStyle.background.icon(),
                onClick = { onPickerRequested(SettingsMobilePicker.SUBTITLE_BACKGROUND) },
            )
            SettingsMobileOptionRow(
                label = stringResource(Res.string.settings_subtitle_edge_title),
                value = state.subtitleStyle.edge.label(),
                valueIcon = state.subtitleStyle.edge.icon(),
                onClick = { onPickerRequested(SettingsMobilePicker.SUBTITLE_EDGE) },
            )
        }
    }
}
