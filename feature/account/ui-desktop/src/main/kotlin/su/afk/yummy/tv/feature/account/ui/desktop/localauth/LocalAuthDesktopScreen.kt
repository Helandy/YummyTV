package su.afk.yummy.tv.feature.account.ui.desktop.localauth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.action_qr
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.qr_camera
import su.afk.yummy.tv.feature.account.account.model.AccountUiError
import su.afk.yummy.tv.feature.account.localauth.LocalAuthState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_error_local_auth_pin_expired
import su.afk.yummy.tv.feature.account.resources.account_error_local_auth_sign_in_failed
import su.afk.yummy.tv.feature.account.resources.account_error_local_auth_too_many_attempts
import su.afk.yummy.tv.feature.account.resources.account_error_transfer_failed
import su.afk.yummy.tv.feature.account.resources.account_local_auth_discovery_empty
import su.afk.yummy.tv.feature.account.resources.account_local_auth_discovery_hint
import su.afk.yummy.tv.feature.account.resources.account_local_auth_discovery_title
import su.afk.yummy.tv.feature.account.resources.account_local_auth_enter_pin
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_invalid_pin
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_on_tv
import su.afk.yummy.tv.feature.account.resources.account_local_auth_mobile_search_again
import su.afk.yummy.tv.feature.account.resources.account_local_auth_mobile_searching
import su.afk.yummy.tv.feature.account.resources.account_local_auth_mobile_transferred_hint
import su.afk.yummy.tv.feature.account.resources.account_local_auth_mobile_transferred_title
import su.afk.yummy.tv.feature.account.resources.account_local_auth_transfer_button
import su.afk.yummy.tv.feature.account.ui.desktop.utils.readPairingQr
import su.afk.yummy.tv.feature.account.ui.desktop.utils.scanPairingCamera
import javax.swing.JFileChooser
import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun LocalAuthDesktopScreen(
    state: LocalAuthState.State,
    effect: Flow<LocalAuthState.Effect>,
    onEvent: (LocalAuthState.Event) -> Unit,
) {
    LaunchedEffect(Unit) {
        onEvent(LocalAuthState.Event.ScreenOpened)
        // Desktop does not have Android's runtime nearby-device permission gate.
        onEvent(LocalAuthState.Event.PermissionResult(granted = true))
    }
    LaunchedEffect(effect) { effect.collect { /* Completion is reflected in the state. */ } }

    BaseDesktopScreen(
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = {
                    onEvent(LocalAuthState.Event.BackSelected)
                }, modifier = Modifier.testTag("localAuthBack")) {
                    Text(stringResource(su.afk.yummy.tv.core.designsystem.desktop.Res.string.desktop_back))
                }
                Text(
                    stringResource(Res.string.account_local_auth_login_on_tv),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.isTransferred) {
                Text(
                    stringResource(Res.string.account_local_auth_mobile_transferred_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    stringResource(Res.string.account_local_auth_mobile_transferred_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            val scope = rememberCoroutineScope()
            var scanning by remember { mutableStateOf(false) }
            TextButton(
                enabled = !scanning && !state.isTransferring,
                modifier = Modifier.testTag(
                    "scanCamera",
                ),
                onClick = {
                    scanning = true
                    scope.launch {
                        try {
                            val code = withContext(Dispatchers.IO) { runCatching { scanPairingCamera() }.getOrNull() }
                            onEvent(
                                if (code ==
                                    null
                                ) {
                                    LocalAuthState.Event.QrScanFailed
                                } else {
                                    LocalAuthState.Event.QrScanned(code)
                                },
                            )
                        } finally {
                            scanning = false
                        }
                    }
                },
            ) { Text(stringResource(DRes.string.qr_camera)) }
            TextButton(
                enabled = !state.isTransferring,
                modifier = Modifier.testTag("pairingQrFile"),
                onClick = {
                    val picker = JFileChooser()
                    if (picker.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        scope.launch {
                            val code = withContext(Dispatchers.IO) { readPairingQr(picker.selectedFile) }
                            onEvent(
                                if (code ==
                                    null
                                ) {
                                    LocalAuthState.Event.QrScanFailed
                                } else {
                                    LocalAuthState.Event.QrScanned(code)
                                },
                            )
                        }
                    }
                },
            ) { Text(stringResource(DesktopRes.string.action_qr)) }
            Text(
                stringResource(Res.string.account_local_auth_discovery_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(Res.string.account_local_auth_discovery_title),
                style = MaterialTheme.typography.titleLarge,
            )

            if (state.isSearching && state.devices.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(Res.string.account_local_auth_mobile_searching))
                }
            } else if (state.devices.isEmpty()) {
                Text(
                    stringResource(Res.string.account_local_auth_discovery_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        onEvent(LocalAuthState.Event.RetrySearchSelected)
                        onEvent(LocalAuthState.Event.PermissionResult(granted = true))
                    },
                    enabled = !state.isTransferring,
                    modifier = Modifier.testTag("localAuthSearchAgain"),
                ) { Text(stringResource(Res.string.account_local_auth_mobile_search_again)) }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.devices.forEach { device ->
                        FilterChip(
                            selected = state.selectedDevice?.id == device.id,
                            onClick = { onEvent(LocalAuthState.Event.DeviceSelected(device)) },
                            label = { Text(device.name) },
                            enabled = !state.isTransferring,
                            modifier = Modifier.testTag("localAuthDevice_${device.id}"),
                        )
                    }
                }
            }

            state.selectedDevice?.let { device ->
                Text(device.name, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.pin,
                    onValueChange = { onEvent(LocalAuthState.Event.PinChanged(it)) },
                    label = { Text(stringResource(Res.string.account_local_auth_enter_pin)) },
                    singleLine = true,
                    enabled = !state.isTransferring,
                    modifier = Modifier.fillMaxWidth().testTag("localAuthPin"),
                )
            }

            state.error?.let { error ->
                val resource = when (error) {
                    AccountUiError.LOCAL_AUTH_INVALID_PIN -> Res.string.account_local_auth_error_invalid_pin
                    AccountUiError.LOCAL_AUTH_PIN_EXPIRED -> Res.string.account_error_local_auth_pin_expired
                    AccountUiError.LOCAL_AUTH_TOO_MANY_ATTEMPTS -> Res.string.account_error_local_auth_too_many_attempts
                    AccountUiError.LOCAL_AUTH_SIGN_IN_FAILED -> Res.string.account_error_local_auth_sign_in_failed
                    else -> Res.string.account_error_transfer_failed
                }
                Text(
                    stringResource(resource),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("localAuthError"),
                )
            }

            Button(
                onClick = { onEvent(LocalAuthState.Event.TransferSelected) },
                enabled = state.canTransfer,
                modifier = Modifier.testTag("localAuthTransfer"),
            ) {
                if (state.isTransferring) {
                    CircularProgressIndicator()
                } else {
                    Text(stringResource(Res.string.account_local_auth_transfer_button))
                }
            }
        }
    }
}
