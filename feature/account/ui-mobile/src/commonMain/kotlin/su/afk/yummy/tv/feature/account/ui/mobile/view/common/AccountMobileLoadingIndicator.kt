package su.afk.yummy.tv.feature.account.ui.mobile.view.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileSectionLoading

@Composable
internal fun AccountMobileLoadingIndicator(
    modifier: Modifier = Modifier,
) {
    MobileSectionLoading(modifier = modifier)
}
