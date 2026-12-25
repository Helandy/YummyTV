package su.afk.yummy.tv.feature.details.ui.mobile.episodes.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.MobilePickerItem
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.MobilePickerItems
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_quality_empty
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_quality_prompt
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_quality_title
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun EpisodeDownloadQualitySheet(
    selection: EpisodesState.EpisodeDownloadQualitySelection,
    onSelected: (EpisodesState.EpisodeDownloadQualityOption) -> Unit,
    onPresetChange: () -> Unit,
    onDismiss: () -> Unit,
) {
    BaseBottomSheet(
        onDismissRequest = onDismiss,
        titleContent = {
            EpisodeDownloadSheetTitle(
                title = stringResource(Res.string.details_mobile_download_quality_title),
                subtitle = stringResource(Res.string.details_mobile_download_quality_prompt),
            )
        },
    ) {
        selection.presetLabel?.let { label ->
            EpisodeDownloadPresetInfo(label = label, onChange = onPresetChange)
        }
        if (selection.options.isEmpty()) {
            MobileMessage(
                title = stringResource(Res.string.details_mobile_download_quality_empty),
                icon = Icons.Filled.Info,
                fillMaxSize = false,
            )
        } else {
            val items = remember(selection.options) {
                selection.options.map { option ->
                    MobilePickerItem(
                        key = "${option.label}|${option.url}",
                        title = option.label,
                        onClick = { onSelected(option) },
                    )
                }
            }
            MobilePickerItems(items)
        }
    }
}
