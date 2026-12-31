package su.afk.yummy.tv.ios.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.ReleaseNotesMarkdown
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import yummytv.iosshared.generated.resources.ios_common_retry
import yummytv.iosshared.generated.resources.ios_update_history_empty
import yummytv.iosshared.generated.resources.ios_update_history_load_error
import yummytv.iosshared.generated.resources.ios_update_history_load_more
import yummytv.iosshared.generated.resources.ios_update_history_title
import yummytv.iosshared.generated.resources.ios_update_prerelease_badge
import yummytv.iosshared.generated.resources.ios_update_version_title
import yummytv.iosshared.generated.resources.Res as IosRes

@Composable
internal fun IosReleaseHistoryScreen(
    onBack: () -> Unit,
    getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    settingsStore: SettingsStore,
    versionName: String,
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<AppReleaseNotes>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasNext by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    fun load(
        targetPage: Int,
        append: Boolean,
    ) {
        scope.launch {
            if (append) loadingMore = true else loading = true
            error = false
            val includeBeta = runSuspendCatching { settingsStore.betaUpdatesEnabled.first() }
                .getOrDefault(false)
            runSuspendCatching {
                getAppReleaseHistory(
                    currentVersion = versionName,
                    includePrerelease = includeBeta,
                    page = targetPage,
                )
            }.onSuccess { result ->
                items = if (append) items + result.items else result.items
                page = targetPage
                hasNext = result.hasNext
            }.onFailure {
                if (!append) error = true
            }
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(Unit) {
        load(targetPage = 1, append = false)
    }

    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = stringResource(IosRes.string.ios_update_history_title),
                onBack = onBack,
            )
        },
    ) {
        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(IosRes.string.ios_update_history_load_error),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { load(targetPage = 1, append = false) }) {
                        Text(stringResource(IosRes.string.ios_common_retry))
                    }
                }
            }

            items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(IosRes.string.ios_update_history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items, key = { it.version }) { note ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(IosRes.string.ios_update_version_title, note.version),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    val meta = buildList {
                                        if (note.isPrerelease) {
                                            add(stringResource(IosRes.string.ios_update_prerelease_badge))
                                        }
                                        note.publishedDate?.takeIf(String::isNotBlank)?.let(::add)
                                    }.joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (note.changelog.isNotBlank()) {
                                    ReleaseNotesMarkdown(
                                        markdown = note.changelog,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    if (hasNext) {
                        item(key = "load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (loadingMore) {
                                    CircularProgressIndicator()
                                } else {
                                    OutlinedButton(onClick = { load(targetPage = page + 1, append = true) }) {
                                        Text(stringResource(IosRes.string.ios_update_history_load_more))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
