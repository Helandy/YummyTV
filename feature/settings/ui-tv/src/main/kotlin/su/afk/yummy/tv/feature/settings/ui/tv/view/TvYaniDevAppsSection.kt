package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.feature.settings.model.YaniDevAppsSectionState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_apply
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_apply_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_apply_confirm_title
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_delete
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_delete_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_delete_confirm_title
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_empty
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_error_fallback
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_refresh
import su.afk.yummy.tv.feature.settings.resources.settings_yani_dev_apps_title
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft

/** TV-раскрывашка со списком developer-приложений пользователя и действиями «Использовать токен» и «Удалить». */
@Composable
internal fun TvYaniDevAppsSection(
    section: YaniDevAppsSectionState,
    upFocusRequester: FocusRequester,
    restoreUpToTab: Boolean,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onApply: (Int) -> Unit,
    onDelete: (Int) -> Unit,
) {
    var pendingApply by remember { mutableStateOf<YaniDevAppSummary?>(null) }
    var pendingDelete by remember { mutableStateOf<YaniDevAppSummary?>(null) }
    val leftRestoreModifier = if (restoreUpToTab) {
        Modifier.restoreCategoryFocusOnLeft(upFocusRequester)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val title = buildString {
            append(stringResource(Res.string.settings_yani_dev_apps_title))
            if (section.hasLoaded) append(" (${section.apps.size})")
        }
        TvApiActionRow(
            icon = Icons.Filled.Apps,
            label = title,
            trailingIcon = if (section.expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            isLoading = section.expanded && section.isLoading,
            onClick = onToggle,
            modifier = leftRestoreModifier,
        )

        AnimatedVisibility(visible = section.expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                section.errorMessage?.let { error ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = error.ifBlank { stringResource(Res.string.settings_yani_dev_apps_error_fallback) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TvDialogButton(
                            onClick = onRefresh,
                            modifier = leftRestoreModifier,
                        ) {
                            Text(stringResource(CoreRes.string.common_retry))
                        }
                    }
                }

                if (!section.isLoading && section.hasLoaded && section.apps.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.settings_yani_dev_apps_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }

                section.apps.forEach { app ->
                    val isBusy = section.busyAppId == app.appId
                    val actionsEnabled = section.busyAppId == null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = app.name.ifBlank { "#${app.appId}" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "#${app.appId}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (app.description.isNotBlank()) {
                                Text(
                                    text = app.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TvDialogButton(
                                    onClick = { pendingApply = app },
                                    enabled = actionsEnabled,
                                    modifier = leftRestoreModifier,
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Text(stringResource(Res.string.settings_yani_dev_apps_apply))
                                    }
                                }
                                TvDialogButton(
                                    onClick = { pendingDelete = app },
                                    enabled = actionsEnabled,
                                ) {
                                    Text(stringResource(Res.string.settings_yani_dev_apps_delete))
                                }
                            }
                        }
                    }
                }

                if (!section.isLoading && section.hasLoaded) {
                    TvApiActionRow(
                        icon = Icons.Filled.Refresh,
                        label = stringResource(Res.string.settings_yani_dev_apps_refresh),
                        onClick = onRefresh,
                        modifier = leftRestoreModifier,
                    )
                }
            }
        }
    }

    pendingApply?.let { app ->
        val confirmFocusRequester = remember { FocusRequester() }
        LaunchedEffect(app.appId) { requestFocusUntilTimeout(confirmFocusRequester) }
        TvAlertDialog(
            onDismissRequest = { pendingApply = null },
            title = { Text(stringResource(Res.string.settings_yani_dev_apps_apply_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        Res.string.settings_yani_dev_apps_apply_confirm_message,
                        app.name.ifBlank { "#${app.appId}" },
                    ),
                )
            },
            buttons = {
                TvDialogButton(onClick = { pendingApply = null }) {
                    Text(stringResource(CoreRes.string.common_cancel))
                }
                TvDialogButton(
                    onClick = {
                        pendingApply = null
                        onApply(app.appId)
                    },
                    modifier = Modifier.focusRequester(confirmFocusRequester),
                ) {
                    Text(stringResource(Res.string.settings_yani_dev_apps_apply))
                }
            },
        )
    }

    pendingDelete?.let { app ->
        val cancelFocusRequester = remember { FocusRequester() }
        LaunchedEffect(app.appId) { requestFocusUntilTimeout(cancelFocusRequester) }
        TvAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(Res.string.settings_yani_dev_apps_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        Res.string.settings_yani_dev_apps_delete_confirm_message,
                        app.name.ifBlank { "#${app.appId}" },
                    ),
                )
            },
            buttons = {
                TvDialogButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.focusRequester(cancelFocusRequester),
                ) {
                    Text(stringResource(CoreRes.string.common_cancel))
                }
                TvDialogButton(
                    onClick = {
                        pendingDelete = null
                        onDelete(app.appId)
                    },
                ) {
                    Text(stringResource(Res.string.settings_yani_dev_apps_delete))
                }
            },
        )
    }
}
