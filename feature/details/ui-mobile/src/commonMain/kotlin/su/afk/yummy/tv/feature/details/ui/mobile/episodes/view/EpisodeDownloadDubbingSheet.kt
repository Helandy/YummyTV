package su.afk.yummy.tv.feature.details.ui.mobile.episodes.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.core.designsystem.utils.dubbingLogoRes
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_dubbings_title
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_dubbing_empty
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_other_dubbing_empty
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.MobilePickerItem
import su.afk.yummy.tv.feature.details.ui.mobile.details.view.MobilePickerItems
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.utils.blocksNewDownload
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun EpisodeDownloadDubbingSheet(
    selection: EpisodesState.EpisodeDownloadDubbingSelection,
    onSelected: (List<AnimeVideo>) -> Unit,
    onDismiss: () -> Unit,
) {
    BaseBottomSheet(
        onDismissRequest = onDismiss,
        titleContent = {
            EpisodeDownloadSheetTitle(
                title = stringResource(
                    Res.string.details_episode_dubbings_title,
                    selection.episode,
                ),
            )
        },
    ) {
        if (selection.options.isEmpty()) {
            MobileMessage(
                title = stringResource(
                    if (selection.hasAlternativeDubbings) {
                        Res.string.details_mobile_download_other_dubbing_empty
                    } else {
                        Res.string.details_mobile_download_dubbing_empty
                    },
                ),
                icon = Icons.Filled.Info,
                fillMaxSize = false,
            )
        } else {
            val items = remember(selection.options) {
                selection.options.map { option ->
                    MobilePickerItem(
                        key = option.title,
                        title = option.title.dubbingDisplayName(),
                        logoName = option.title,
                        logoRes = dubbingLogoRes(option.title),
                        logoFallbackIcon = Icons.Filled.Mic,
                        subtitle = option.subtitle,
                        views = option.views,
                        episodeCount = option.episodeCount,
                        enabled = !option.resolving && !option.status.blocksNewDownload(),
                        accentTitle = true,
                        trailing = { EpisodeDownloadStatusIcon(option.status, option.resolving) },
                        onClick = { onSelected(option.videos) },
                    )
                }
            }
            MobilePickerItems(items)
        }
    }
}
