package su.afk.yummy.tv.feature.account.ui.tv.view.common

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage

@Composable
internal fun EmptyText(text: String) {
    TvStateMessage(
        title = text,
        fillMaxSize = false,
    )
}
