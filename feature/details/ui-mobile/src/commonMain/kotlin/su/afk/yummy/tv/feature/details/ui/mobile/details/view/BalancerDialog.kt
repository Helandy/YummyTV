package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.player.isExtraSourceUrl
import su.afk.yummy.tv.core.designsystem.components.SourceStarButton
import su.afk.yummy.tv.core.designsystem.utils.balancerFallbackIcon
import su.afk.yummy.tv.core.designsystem.utils.balancerLogoRes
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_balancer_title
import su.afk.yummy.tv.feature.details.resources.details_mobile_unsupported_player
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.MobilePickerItem
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.utils.playerLabel
@Composable
internal fun BalancerDialog(
    picker: BalancerPickerState,
    onConfirmed: (AnimeVideo) -> Unit,
    onStarClick: (playerName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    MobilePickerBottomSheet(
        title = stringResource(Res.string.details_balancer_title, picker.episodeNumber),
        onDismiss = onDismiss,
    ) {
        MobilePickerItems(
            animateCloseOnClick = true,
            items = picker.options.map { option ->
                MobilePickerItem(
                    key = "${option.playerName}:${option.video.id}",
                    title = if (option.isSupported) {
                        option.playerName.playerLabel()
                    } else {
                        stringResource(
                            Res.string.details_mobile_unsupported_player,
                            option.playerName.playerLabel(),
                        )
                    },
                    logoName = option.playerName.playerLabel(),
                    logoRes = balancerLogoRes(option.playerName),
                    logoFallbackIcon = balancerFallbackIcon(option.playerName),
                    subtitle = option.video.dubbing.dubbingDisplayName(),
                    views = option.video.views,
                    isExternal = option.video.iframeUrl.isExtraSourceUrl(),
                    episodeCount = option.episodeCount,
                    emphasizedSubtitle = true,
                    enabled = option.isSupported,
                    accentTitle = true,
                    trailing = {
                        SourceStarButton(
                            starred = option.isStarred,
                            onClick = { onStarClick(option.playerName) },
                        )
                    },
                    onClick = { onConfirmed(option.video) },
                )
            },
        )
    }
}
