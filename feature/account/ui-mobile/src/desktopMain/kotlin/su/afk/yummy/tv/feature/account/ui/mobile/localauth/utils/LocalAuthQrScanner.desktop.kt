package su.afk.yummy.tv.feature.account.ui.mobile.localauth.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Stable
internal actual class LocalAuthQrScannerState(
    private val onFailed: () -> Unit,
) {
    actual val isPreparing: Boolean = false
    actual fun scan() {
        onFailed()
    }
}

@Composable
internal actual fun rememberLocalAuthQrScanner(
    onScanned: (String) -> Unit,
    onFailed: () -> Unit,
): LocalAuthQrScannerState {
    val currentOnFailed by rememberUpdatedState(onFailed)
    return remember { LocalAuthQrScannerState(onFailed = { currentOnFailed() }) }
}
