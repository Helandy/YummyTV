package su.afk.yummy.tv.feature.account.ui.mobile.view.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun AccountMobileHCaptcha(
    siteKey: String,
    onSolved: (String) -> Unit,
    onExpired: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
)
