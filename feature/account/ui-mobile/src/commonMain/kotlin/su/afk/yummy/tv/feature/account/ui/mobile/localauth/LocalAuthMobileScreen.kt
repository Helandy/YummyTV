package su.afk.yummy.tv.feature.account.ui.mobile.localauth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_back
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.InlineError
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.permissions.rememberLocalNetworkPermissionGate
import su.afk.yummy.tv.core.designsystem.permissions.rememberMissingLocalNetworkPermissionNames
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.localauth.LocalAuthState
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.accountErrorMessage
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.utils.rememberLocalAuthQrScanner
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthDeviceCard
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthSearchStatus
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthTransferredContent
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_local_auth_discovery_hint
import su.afk.yummy.tv.feature.account.resources.account_local_auth_enter_pin
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_on_tv
import su.afk.yummy.tv.feature.account.resources.account_local_auth_mobile_search_again
import su.afk.yummy.tv.feature.account.resources.account_local_auth_permission_denied
import su.afk.yummy.tv.feature.account.resources.account_local_auth_transfer_button
import su.afk.yummy.tv.feature.account.resources.account_local_auth_transfer_success
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthPinInput
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthScanQrButton
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalAuthWaitingDevice
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.view.LocalNetworkPermissionMobileDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalAuthMobileScreen(
    state: LocalAuthState.State,
    effect: Flow<LocalAuthState.Effect>,
    onEvent: (LocalAuthState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val missingPermissionNames = rememberMissingLocalNetworkPermissionNames()
    val transferSuccessMessage = stringResource(Res.string.account_local_auth_transfer_success)
    val permissionDeniedMessage = stringResource(Res.string.account_local_auth_permission_denied)

    // Поиск ТВ по NSD требует NEARBY_WIFI_DEVICES (Android 13+), а с Android 16 —
    // ещё и ACCESS_LOCAL_NETWORK. Перед системным запросом объясняем, зачем они.
    val permissionGate = rememberLocalNetworkPermissionGate(
        onGranted = { onEvent(LocalAuthState.Event.PermissionResult(granted = true)) },
        onDenied = {
            onEvent(
                LocalAuthState.Event.PermissionResult(
                    granted = false,
                    missing = missingPermissionNames(),
                ),
            )
            showToast(permissionDeniedMessage)
        },
    )

    // Повтор поиска прямо с экрана: если разрешения уже есть, gate сразу отдаст onGranted.
    val restartSearch = {
        onEvent(LocalAuthState.Event.RetrySearchSelected)
        permissionGate.start()
    }

    val qrScanner = rememberLocalAuthQrScanner(
        onScanned = { raw -> onEvent(LocalAuthState.Event.QrScanned(raw)) },
        onFailed = { onEvent(LocalAuthState.Event.QrScanFailed) },
    )

    LaunchedEffect(Unit) {
        onEvent(LocalAuthState.Event.ScreenOpened)
        permissionGate.start()
    }

    LocalNetworkPermissionMobileDialog(
        step = permissionGate.step,
        onConfirm = permissionGate::confirm,
        onOpenSettings = permissionGate::openSettings,
        onDismiss = permissionGate::dismiss,
    )

    effect.collectAsEffect { effectItem ->
        when (effectItem) {
            LocalAuthState.Effect.TransferSuccess ->
                showToast(transferSuccessMessage)
        }
    }

    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.account_local_auth_login_on_tv)) },
                navigationIcon = {
                    IconButton(onClick = { onEvent(LocalAuthState.Event.BackSelected) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreRes.string.common_back),
                        )
                    }
                },
                actions = {
                    if (!state.isTransferred) {
                        IconButton(onClick = restartSearch, enabled = !state.isTransferring) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(
                                    Res.string.account_local_auth_mobile_search_again,
                                ),
                            )
                        }
                    }
                },
            )
        },
    ) {
        if (state.isTransferred) {
            LocalAuthTransferredContent(onDone = { onEvent(LocalAuthState.Event.BackSelected) })
            return@BaseScreen
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.account_local_auth_discovery_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LocalAuthScanQrButton(
                enabled = !state.isTransferring,
                isPreparing = qrScanner.isPreparing,
                onClick = { qrScanner.scan() },
            )

            if (state.pendingDeviceId != null) {
                LocalAuthWaitingDevice()
            }

            if (state.devices.isEmpty()) {
                LocalAuthSearchStatus(
                    isSearching = state.isSearching,
                    isPermissionDenied = state.isPermissionDenied,
                    onRetry = restartSearch,
                    onOpenSettings = permissionGate::openSettings,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .mobileContentMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = state.devices, key = { it.id }) { device ->
                        LocalAuthDeviceCard(
                            device = device,
                            isSelected = state.selectedDevice?.id == device.id,
                            onClick = { onEvent(LocalAuthState.Event.DeviceSelected(device)) },
                        )
                    }
                }
            }

            if (state.selectedDevice != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(Res.string.account_local_auth_enter_pin),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LocalAuthPinInput(
                        pin = state.pin,
                        enabled = !state.isTransferring,
                        isError = state.error != null,
                        onPinChange = { onEvent(LocalAuthState.Event.PinChanged(it)) },
                        onCompleted = { onEvent(LocalAuthState.Event.TransferSelected) },
                    )
                }
            }

            state.error.accountErrorMessage()?.let { message ->
                InlineError(message = message)
            }

            Button(
                onClick = { onEvent(LocalAuthState.Event.TransferSelected) },
                enabled = state.canTransfer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isTransferring) {
                    YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.account_local_auth_transfer_button))
                }
            }
        }
    }
}
