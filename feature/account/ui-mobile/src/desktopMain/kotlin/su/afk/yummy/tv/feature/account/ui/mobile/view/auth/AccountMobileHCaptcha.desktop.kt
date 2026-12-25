package su.afk.yummy.tv.feature.account.ui.mobile.view.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal actual fun AccountMobileHCaptcha(
    siteKey: String,
    onSolved: (String) -> Unit,
    onExpired: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier,
) {
    LaunchedEffect(siteKey) { onFailed() }
    Box(
        modifier = modifier.defaultMinSize(minHeight = 120.dp),
        contentAlignment = Alignment.Center,
    ) {}
}
