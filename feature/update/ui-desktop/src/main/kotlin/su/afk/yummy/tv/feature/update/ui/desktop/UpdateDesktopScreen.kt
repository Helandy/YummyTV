package su.afk.yummy.tv.feature.update.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.action_more
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_changelog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_count
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_no_notes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_open_releases
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_prerelease
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_required
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_version
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.core.designsystem.desktop.update_check
import su.afk.yummy.tv.core.designsystem.desktop.update_current
import su.afk.yummy.tv.core.designsystem.desktop.update_failed
import su.afk.yummy.tv.core.designsystem.desktop.update_get
import su.afk.yummy.tv.core.designsystem.desktop.update_page
import su.afk.yummy.tv.feature.settings.ReleaseHistoryEffect
import su.afk.yummy.tv.feature.settings.ReleaseHistoryEvent
import su.afk.yummy.tv.feature.settings.ReleaseHistoryState
import su.afk.yummy.tv.feature.settings.model.ReleaseCheck
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus

@Composable
fun UpdateDesktopScreen(
    state: ReleaseHistoryState,
    effect: Flow<ReleaseHistoryEffect>,
    onEvent: (ReleaseHistoryEvent) -> Unit,
) {
    val (destination, status, check) = state
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    LaunchedEffect(effect, uriHandler) {
        effect.collect { action ->
            when (action) {
                is ReleaseHistoryEffect.OpenUri -> uriHandler.openUri(action.url)
            }
        }
    }
    val loaded = status as? ReleaseNotesStatus.Loaded
    val notes = loaded?.items.orEmpty()
    val loading = status == ReleaseNotesStatus.Loading || loaded?.loadingMore == true
    val failed = status == ReleaseNotesStatus.Error || loaded?.loadMoreFailed == true
    val more = loaded?.nextPage != null

    BaseDesktopScreen(
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!destination.required) {
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Back,
                        contentDescription = stringResource(Res.string.desktop_back),
                        onClick = { onEvent(ReleaseHistoryEvent.Back) },
                        size = 42.dp,
                        modifier = Modifier.testTag("updateBack"),
                    )
                }
                Text(
                    text = stringResource(
                        if (destination.version.isBlank()) {
                            Res.string.desktop_updates_title
                        } else {
                            Res.string.desktop_update_title
                        },
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(end = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopPrimaryPill(
                        text = stringResource(Res.string.update_check),
                        icon = DesktopIcons.Refresh,
                        enabled = check != ReleaseCheck.Loading,
                        onClick = { onEvent(ReleaseHistoryEvent.Check) },
                        height = 40.dp,
                        modifier = Modifier.testTag("checkVersion"),
                    )
                    DesktopTonalPill(
                        text = stringResource(Res.string.desktop_update_open_releases),
                        icon = DesktopIcons.OpenExternal,
                        onClick = { onEvent(ReleaseHistoryEvent.OpenReleases) },
                        height = 40.dp,
                        modifier = Modifier.testTag("openOfficialReleases"),
                    )
                }

                when (check) {
                    ReleaseCheck.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    ReleaseCheck.Idle -> Unit
                    ReleaseCheck.Failed -> Text(
                        text = stringResource(Res.string.update_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                    ReleaseCheck.Current -> Text(
                        text = stringResource(Res.string.update_current),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    is ReleaseCheck.Available -> DesktopPrimaryPill(
                        text =
                        stringResource(if (check.installer) Res.string.update_get else Res.string.update_page) + " · " +
                            check.version,
                        icon = DesktopIcons.Downloads,
                        onClick = { onEvent(ReleaseHistoryEvent.OpenLatest) },
                        modifier = Modifier.testTag("getUpdate"),
                    )
                }

                if (destination.version.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.desktop_update_version, destination.version),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            if (destination.required) {
                                Text(
                                    stringResource(Res.string.desktop_update_required),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            if (destination.isPrerelease) {
                                Text(
                                    stringResource(Res.string.desktop_update_prerelease),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (destination.updatesCount > 0) {
                                Text(stringResource(Res.string.desktop_update_count, destination.updatesCount))
                            }
                            if (destination.changelog.isNotBlank()) {
                                Text(
                                    text = destination.changelog,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().testTag("updateChangelog"),
                                )
                            }
                        }
                    }
                }

                DesktopSectionHeader(title = stringResource(Res.string.desktop_update_changelog))

                notes.forEach { entry ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = listOfNotNull(
                                    if (entry.isPrerelease) entry.version + "-beta" else entry.version,
                                    entry.date,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = entry.notes.ifBlank { stringResource(Res.string.desktop_update_no_notes) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("release_${entry.version}"),
                            )
                        }
                    }
                }

                when {
                    loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    failed -> DesktopPrimaryPill(
                        text = stringResource(Res.string.desktop_retry),
                        icon = DesktopIcons.Refresh,
                        onClick = { onEvent(ReleaseHistoryEvent.Load) },
                        modifier = Modifier.testTag("retryHistory"),
                    )
                    more -> DesktopTonalPill(
                        text = stringResource(Res.string.action_more),
                        onClick = { onEvent(ReleaseHistoryEvent.Load) },
                        modifier = Modifier.testTag("moreHistory"),
                    )
                    notes.isEmpty() -> Text(
                        text = stringResource(Res.string.desktop_update_no_notes),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
