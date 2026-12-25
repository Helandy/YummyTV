package su.afk.yummy.tv.feature.account.ui.mobile.localauth.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

@Stable
internal expect class LocalAuthQrScannerState {
    val isPreparing: Boolean
    fun scan()
}

@Composable
internal expect fun rememberLocalAuthQrScanner(
    onScanned: (String) -> Unit,
    onFailed: () -> Unit,
): LocalAuthQrScannerState
