package su.afk.yummy.tv.feature.update.ui.common.android.view

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.components.ReleaseNotesMarkdown
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.dialog.TvDialogActionsFlow
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.feature.update.UpdateState
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.update.ui.common.android.R
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
fun UpdateDialog(
    dest: UpdateDestination,
    status: UpdateState.State.Status,
    onEvent: (UpdateState.Event) -> Unit,
) {
    LaunchedEffect(dest) {
        onEvent(
            UpdateState.Event.Init(
                version = dest.version,
                apkUrl = dest.apkUrl,
                changelog = dest.changelog,
                required = dest.required,
                updatesCount = dest.updatesCount,
                isPrerelease = dest.isPrerelease,
            ),
        )
    }

    val configuration = LocalConfiguration.current
    val isTelevision = configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    val maxDialogWidth = if (isTelevision) 760.dp else 680.dp
    val horizontalFill = if (isTelevision) 0.72f else 0.92f
    val dialogPadding = if (configuration.screenWidthDp < 420) 20.dp else 32.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(horizontalFill)
                .widthIn(max = maxDialogWidth)
                .heightIn(max = (configuration.screenHeightDp * 0.9f).dp)
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(dialogPadding),
        ) {
            when (status) {
                is UpdateState.State.Status.Available -> AvailableContent(status, onEvent)
                is UpdateState.State.Status.Downloading -> DownloadingContent(status)
                is UpdateState.State.Status.Installing -> InstallingContent()
                is UpdateState.State.Status.Error -> ErrorContent(status, isTelevision, onEvent)
                else -> {}
            }
        }
    }
}

@Composable
private fun AvailableContent(
    status: UpdateState.State.Status.Available,
    onEvent: (UpdateState.Event) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isTelevision = configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    val changelogMinHeight = 80.dp
    val changelogMaxHeight = when {
        configuration.screenHeightDp < 640 -> 260.dp
        isTelevision -> 380.dp
        else -> 360.dp
    }
    val closeFocus = remember { FocusRequester() }
    val updateFocus = remember { FocusRequester() }
    val changelogScrollState = rememberScrollState()
    val changelogFocus = remember { FocusRequester() }
    val updateInteractionSource = remember { MutableInteractionSource() }
    val updateFocused by updateInteractionSource.collectIsFocusedAsState()
    val scope = rememberCoroutineScope()
    var changelogFocused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { updateFocus.requestFocus() }
    }

    Column {
        Text(
            text = stringResource(
                when {
                    status.ready -> R.string.update_ready_title
                    status.required -> R.string.update_required_title
                    else -> R.string.update_available_title
                },
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (status.isPrerelease) {
                stringResource(R.string.update_version_beta, status.version.substringBefore('-'))
            } else {
                stringResource(R.string.update_version, status.version)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        if (status.ready) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF43A047),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.update_ready_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        if (status.updatesCount > 1) {
            Text(
                text = pluralStringResource(
                    R.plurals.update_updates_count,
                    status.updatesCount,
                    status.updatesCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (status.required) {
            Spacer(Modifier.height(16.dp))
            RequiredUpdateBanner()
        }

        if (status.changelog.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.update_changelog_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = changelogMinHeight, max = changelogMaxHeight)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .border(
                        width = if (changelogFocused) 2.dp else 1.dp,
                        color = if (changelogFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(8.dp),
                    )
                    .focusRequester(changelogFocus)
                    .onFocusChanged { changelogFocused = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                        val delta = when (event.key) {
                            Key.DirectionDown -> 72
                            Key.DirectionUp -> -72
                            else -> return@onPreviewKeyEvent false
                        }
                        val target = (changelogScrollState.value + delta)
                            .coerceIn(0, changelogScrollState.maxValue)
                        if (target == changelogScrollState.value) return@onPreviewKeyEvent false

                        scope.launch { changelogScrollState.animateScrollTo(target) }
                        true
                    }
                    .focusable()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                ReleaseNotesMarkdown(
                    markdown = status.changelog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(changelogScrollState),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        if (isTelevision) {
            TvDialogActionsFlow {
                if (!status.required) {
                    TvDialogButton(
                        onClick = { onEvent(UpdateState.Event.Dismiss) },
                        modifier = Modifier
                            .widthIn(min = 160.dp)
                            .focusRequester(closeFocus),
                    ) {
                        Text(text = stringResource(R.string.update_later))
                    }
                }
                TvDialogButton(
                    onClick = { onEvent(UpdateState.Event.ConfirmUpdate(status.apkUrl)) },
                    modifier = Modifier
                        .widthIn(min = 160.dp)
                        .testTag("update_confirm")
                        .focusRequester(updateFocus),
                ) {
                    Text(text = stringResource(if (status.ready) R.string.update_install_ready else R.string.update_install))
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val buttonShape = RoundedCornerShape(8.dp)
                val updateButtonFilled = !isTelevision || updateFocused
                val updateButtonBackground = if (updateButtonFilled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val updateButtonContentColor = if (updateButtonFilled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                if (!status.required) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(closeFocus)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                buttonShape,
                            )
                            .tvFocusableClick(
                                onClick = { onEvent(UpdateState.Event.Dismiss) },
                                shape = buttonShape,
                                focusedScale = 1f,
                            )
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.update_later),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("update_confirm")
                        .focusRequester(updateFocus)
                        .background(updateButtonBackground, buttonShape)
                        .tvFocusableClick(
                            onClick = { onEvent(UpdateState.Event.ConfirmUpdate(status.apkUrl)) },
                            shape = buttonShape,
                            interactionSource = updateInteractionSource,
                            focusedScale = 1f,
                        )
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(if (status.ready) R.string.update_install_ready else R.string.update_install),
                        color = updateButtonContentColor,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (!status.ready) {
            Spacer(Modifier.height(16.dp))
            ManualUpdateHint(isTelevision = isTelevision)
        }
    }
}

@Composable
private fun ManualUpdateHint(isTelevision: Boolean) {
    val releasesUrl = stringResource(R.string.update_manual_release_url)

    Column {
        Text(
            text = stringResource(R.string.update_manual_hint, releasesUrl),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!isTelevision) {
            val context = LocalContext.current
            TextButton(onClick = { context.openExternalUri(releasesUrl) }) {
                Text(text = stringResource(R.string.update_manual_open_releases))
            }
        }
    }
}

@Composable
private fun RequiredUpdateBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(12.dp),
    ) {
        Text(
            text = stringResource(R.string.update_required_message),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun DownloadingContent(status: UpdateState.State.Status.Downloading) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.update_downloading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(
            progress = { status.progress },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${(status.progress * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InstallingContent() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YummyLoadingIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.update_installing),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ErrorContent(
    status: UpdateState.State.Status.Error,
    isTelevision: Boolean,
    onEvent: (UpdateState.Event) -> Unit,
) {
    val retryFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(status.apkUrl) {
        runCatching {
            if (status.apkUrl != null) retryFocus.requestFocus() else closeFocus.requestFocus()
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.update_error_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = status.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        if (isTelevision) {
            TvDialogActionsFlow {
                status.apkUrl?.let { apkUrl ->
                    TvDialogButton(
                        onClick = { onEvent(UpdateState.Event.RetryUpdate(apkUrl)) },
                        modifier = Modifier
                            .widthIn(min = 160.dp)
                            .focusRequester(retryFocus),
                    ) {
                        Text(text = stringResource(CoreR.string.common_retry))
                    }
                }

                if (!status.required) {
                    TvDialogButton(
                        onClick = { onEvent(UpdateState.Event.Dismiss) },
                        modifier = Modifier
                            .widthIn(min = 160.dp)
                            .focusRequester(closeFocus),
                    ) {
                        Text(text = stringResource(CoreR.string.common_close))
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                status.apkUrl?.let { apkUrl ->
                    Box(
                        modifier = Modifier
                            .focusRequester(retryFocus)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                            .tvFocusableClick(onClick = { onEvent(UpdateState.Event.RetryUpdate(apkUrl)) })
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(CoreR.string.common_retry),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                if (!status.required) {
                    Box(
                        modifier = Modifier
                            .focusRequester(closeFocus)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .tvFocusableClick(onClick = { onEvent(UpdateState.Event.Dismiss) })
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(CoreR.string.common_close),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@TvScreenPreview
@Composable
private fun UpdateDialogAvailableTvPreview() = ScreenPreviewTheme {
    UpdateDialog(
        dest = UpdateDestination(
            version = "2.5.0",
            apkUrl = "https://example.com/app.apk",
            changelog = "- Единый стиль кнопок во всех ТВ-диалогах\n- Улучшена навигация с пульта",
        ),
        status = UpdateState.State.Status.Available(
            version = "2.5.0",
            apkUrl = "https://example.com/app.apk",
            changelog = "- Единый стиль кнопок во всех ТВ-диалогах\n- Улучшена навигация с пульта",
            required = false,
            updatesCount = 1,
            isPrerelease = false,
        ),
        onEvent = {},
    )
}

@TvScreenPreview
@Composable
private fun UpdateDialogErrorTvPreview() = ScreenPreviewTheme {
    UpdateDialog(
        dest = UpdateDestination(
            version = "2.5.0",
            apkUrl = "https://example.com/app.apk",
            changelog = "",
        ),
        status = UpdateState.State.Status.Error(
            message = "Не удалось загрузить обновление",
            apkUrl = "https://example.com/app.apk",
            required = false,
        ),
        onEvent = {},
    )
}
