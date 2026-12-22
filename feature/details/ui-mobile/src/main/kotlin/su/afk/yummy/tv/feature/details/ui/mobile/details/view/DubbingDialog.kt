package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.SourceStarButton
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.core.designsystem.utils.dubbingLogoRes
import su.afk.yummy.tv.feature.details.details.model.DubbingOption
import su.afk.yummy.tv.feature.details.details.model.DubbingPickerState
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.MobilePickerItem
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
@Composable
internal fun DubbingDialog(
    picker: DubbingPickerState,
    onSelected: (DubbingOption) -> Unit,
    onStarClick: (DubbingOption) -> Unit,
    onDismiss: () -> Unit,
) {
    MobilePickerBottomSheet(
        title = stringResource(Res.string.details_episode_number, picker.episode),
        onDismiss = onDismiss,
    ) {
        MobilePickerItems(
            animateCloseOnClick = true,
            items = picker.options.map { option ->
                MobilePickerItem(
                    key = option.item.name,
                    title = option.item.name.dubbingDisplayName(),
                    logoName = option.item.name,
                    logoRes = dubbingLogoRes(option.item.name),
                    logoFallbackIcon = Icons.Filled.Mic,
                    subtitle = option.item.supportedBalancers,
                    views = option.item.views,
                    episodeCount = option.item.episodeCount,
                    trailing = {
                        SourceStarButton(starred = option.item.isStarred, onClick = { onStarClick(option) })
                    },
                    onClick = { onSelected(option) },
                )
            },
        )
    }
}
