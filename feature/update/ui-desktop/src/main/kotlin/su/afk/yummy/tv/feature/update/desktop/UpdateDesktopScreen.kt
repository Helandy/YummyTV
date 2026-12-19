package su.afk.yummy.tv.feature.update.desktop

import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes

import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.settings.model.ReleaseCheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_changelog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_count
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_no_notes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_open_releases
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_prerelease
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_required
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_version
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

private const val OFFICIAL_RELEASES_URL = "https://github.com/Helandy/YummyTV/releases"

@Composable
fun UpdateDesktopScreen(
    check: ReleaseCheck,
    onCheck: () -> Unit,
    destination: UpdateDestination,
    status: ReleaseNotesStatus,
    onLoad: () -> Unit,
    onBack: () -> Unit,
) {
    val loaded = status as? ReleaseNotesStatus.Loaded
    val notes = loaded?.items.orEmpty()
    val loading = status == ReleaseNotesStatus.Loading || loaded?.loadingMore == true
    val failed = status == ReleaseNotesStatus.Error || loaded?.loadMoreFailed == true
    val more = loaded?.nextPage != null
    val uriHandler = LocalUriHandler.current
    BaseDesktopScreen(
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("updateBack")) {
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    stringResource(if (destination.version.isBlank()) Res.string.desktop_updates_title else Res.string.desktop_update_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Button(onClick = onCheck, enabled = check != ReleaseCheck.Loading, modifier = Modifier.testTag("checkVersion")) {
                Text(stringResource(DRes.string.update_check))
            }
            when (check) {
                ReleaseCheck.Loading -> LinearProgressIndicator()
                ReleaseCheck.Idle -> Unit
                ReleaseCheck.Failed -> Text(stringResource(DRes.string.update_failed))
                ReleaseCheck.Current -> Text(stringResource(DRes.string.update_current))
                is ReleaseCheck.Available -> Button(onClick = { uriHandler.openUri(check.url) }, modifier = Modifier.testTag("getUpdate")) {
                    Text(stringResource(if (check.installer) DRes.string.update_get else DRes.string.update_page) + " · " + check.version)
                }
            }
            if (destination.version.isNotBlank()) Text(stringResource(Res.string.desktop_update_version, destination.version), style = MaterialTheme.typography.titleLarge)
            if (destination.required) Text(stringResource(Res.string.desktop_update_required), color = MaterialTheme.colorScheme.error)
            if (destination.isPrerelease) Text(stringResource(Res.string.desktop_update_prerelease), color = MaterialTheme.colorScheme.tertiary)
            if (destination.updatesCount > 0) Text(stringResource(Res.string.desktop_update_count, destination.updatesCount))
            Text(stringResource(Res.string.desktop_update_changelog), style = MaterialTheme.typography.titleMedium)
            if (destination.changelog.isNotBlank()) Text(
                destination.changelog,
                modifier = Modifier.fillMaxWidth().testTag("updateChangelog"),
            )
            notes.forEach { entry ->
                Text(listOfNotNull(if (entry.isPrerelease) entry.version + "-beta" else entry.version, entry.date).joinToString(" · "), style = MaterialTheme.typography.titleMedium)
                Text(entry.notes.ifBlank { stringResource(Res.string.desktop_update_no_notes) }, modifier = Modifier.testTag("release_${entry.version}"))
            }
            when {
                loading -> LinearProgressIndicator()
                failed -> Button(onClick = onLoad, modifier = Modifier.testTag("retryHistory")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
                more -> Button(onClick = onLoad, modifier = Modifier.testTag("moreHistory")) {
                    Text(stringResource(Res.string.action_more))
                }
                notes.isEmpty() -> Text(stringResource(Res.string.desktop_update_no_notes))
            }
            Button(onClick = { uriHandler.openUri(OFFICIAL_RELEASES_URL) }, modifier = Modifier.testTag("openOfficialReleases")) {
                Text(stringResource(Res.string.desktop_update_open_releases))
            }
        }
    }
}
