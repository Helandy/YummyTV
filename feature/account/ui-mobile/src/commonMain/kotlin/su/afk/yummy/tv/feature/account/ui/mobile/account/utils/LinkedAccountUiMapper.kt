package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_linked_discord
import su.afk.yummy.tv.feature.account.resources.profile_linked_shikimori
import su.afk.yummy.tv.feature.account.resources.profile_linked_telegram
import su.afk.yummy.tv.feature.account.resources.profile_linked_vk
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@Composable
internal fun LinkedAccountProvider.label(): String = stringResource(
    when (this) {
        LinkedAccountProvider.VK -> Res.string.profile_linked_vk
        LinkedAccountProvider.TELEGRAM -> Res.string.profile_linked_telegram
        LinkedAccountProvider.DISCORD -> Res.string.profile_linked_discord
        LinkedAccountProvider.SHIKIMORI -> Res.string.profile_linked_shikimori
    },
)
