package su.afk.yummy.tv.feature.main.desktop.view

import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.designsystem.desktop.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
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
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_version
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

private const val OFFICIAL_RELEASES_URL = "https://github.com/Helandy/YummyTV/releases"

@Composable
fun UpdateDesktopScreen(
    destination: UpdateDestination,
    version: String,
    history: GetAppReleaseHistoryUseCase,
    beta: Boolean,
    onBack: () -> Unit,
) {
    var page by remember(beta) { mutableIntStateOf(1) }
    var retry by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    val notes = remember(beta) { mutableStateListOf<AppReleaseNotes>() }
    LaunchedEffect(version, beta, page, retry) {
        failed = false
        loading = true
        runSuspendCatching { history(version, beta, page) }
            .onSuccess { result ->
                notes.addAll(result.items.filterNot { entry -> notes.any { it.version == entry.version } })
                more = result.hasNext
            }
            .onFailure { failed = true }
        loading = false
    }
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
                Text(listOfNotNull(entry.version, entry.publishedDate).joinToString(" · "), style = MaterialTheme.typography.titleMedium)
                Text(entry.changelog.ifBlank { stringResource(Res.string.desktop_update_no_notes) }, modifier = Modifier.testTag("release_${entry.version}"))
            }
            when {
                loading -> LinearProgressIndicator()
                failed -> Button(onClick = { retry++ }, modifier = Modifier.testTag("retryHistory")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
                more -> Button(onClick = { page++ }, modifier = Modifier.testTag("moreHistory")) {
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
