package su.afk.yummy.tv.feature.player.ui.mobile.view

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_menu_cast_pip
import su.afk.yummy.tv.feature.player.resources.player_mobile_pip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp

/** Страница «PiP и Cast»: «картинка в картинке» и трансляция на другое устройство. */
@Composable
internal fun MobilePlayerCastPipPage(
    showPictureInPicture: Boolean,
    showCast: Boolean,
    onPictureInPicture: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MobilePlayerMenuPageHeader(title = stringResource(Res.string.player_menu_cast_pip), onBack = onBack)
        if (showPictureInPicture) {
            MobilePlayerMenuRow(
                icon = Icons.Filled.PictureInPictureAlt,
                label = stringResource(Res.string.player_mobile_pip),
                trailing = MobilePlayerMenuRowTrailing.None,
                onClick = onPictureInPicture,
            )
        }
        if (showCast) MobilePlayerCastRow()
    }
}
