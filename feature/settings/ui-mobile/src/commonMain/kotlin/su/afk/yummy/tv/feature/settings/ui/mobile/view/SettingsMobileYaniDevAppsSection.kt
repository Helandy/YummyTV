package su.afk.yummy.tv.feature.settings.ui.mobile.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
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
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes

/** Раскрывающийся список developer-приложений пользователя с действиями «Применить» и «Удалить». */
@Composable
internal fun SettingsMobileYaniDevAppsSection(
    section: YaniDevAppsSectionState,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onApply: (Int) -> Unit,
    onDelete: (Int) -> Unit,
) {
    var pendingApply by remember { mutableStateOf<YaniDevAppSummary?>(null) }
    var pendingDelete by remember { mutableStateOf<YaniDevAppSummary?>(null) }

    SettingsMobileSection {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildString {
                    append(stringResource(Res.string.settings_yani_dev_apps_title))
                    if (section.hasLoaded) {
                        append(" (${section.apps.size})")
                    }
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (section.expanded && !section.isLoading) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(Res.string.settings_yani_dev_apps_refresh),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Icon(
                imageVector = if (section.expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = section.expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                if (section.isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }

                section.errorMessage?.let { error ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = error.ifBlank { stringResource(Res.string.settings_yani_dev_apps_error_fallback) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(CoreRes.string.common_retry))
                        }
                    }
                }

                if (!section.isLoading && section.hasLoaded && section.apps.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.settings_yani_dev_apps_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                section.apps.forEachIndexed { index, app ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    val isBusy = section.busyAppId == app.appId
                    val actionsEnabled = section.busyAppId == null
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = app.name.ifBlank { "#${app.appId}" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "#${app.appId}",
                                style = MaterialTheme.typography.labelSmall,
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = { pendingApply = app },
                                enabled = actionsEnabled,
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(Res.string.settings_yani_dev_apps_apply))
                            }
                            TextButton(
                                onClick = { pendingDelete = app },
                                enabled = actionsEnabled,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.settings_yani_dev_apps_delete))
                            }
                        }
                    }
                }
            }
        }
    }

    pendingApply?.let { app ->
        MobileAlertDialog(
            onDismissRequest = { pendingApply = null },
            title = { Text(stringResource(Res.string.settings_yani_dev_apps_apply_confirm_title)) },
            confirmText = stringResource(Res.string.settings_yani_dev_apps_apply),
            onConfirm = {
                pendingApply = null
                onApply(app.appId)
            },
            dismissText = stringResource(CoreRes.string.common_cancel),
            content = {
                Text(
                    stringResource(
                        Res.string.settings_yani_dev_apps_apply_confirm_message,
                        app.name.ifBlank { "#${app.appId}" },
                    ),
                )
            },
        )
    }

    pendingDelete?.let { app ->
        MobileAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(Res.string.settings_yani_dev_apps_delete_confirm_title)) },
            confirmText = stringResource(Res.string.settings_yani_dev_apps_delete),
            onConfirm = {
                pendingDelete = null
                onDelete(app.appId)
            },
            dismissText = stringResource(CoreRes.string.common_cancel),
            content = {
                Text(
                    stringResource(
                        Res.string.settings_yani_dev_apps_delete_confirm_message,
                        app.name.ifBlank { "#${app.appId}" },
                    ),
                )
            },
        )
    }
}
