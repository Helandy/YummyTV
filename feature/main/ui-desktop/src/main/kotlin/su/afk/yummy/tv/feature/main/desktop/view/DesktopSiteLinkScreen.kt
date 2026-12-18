package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState
import su.afk.yummy.tv.feature.details.utils.desktopAnimeSiteSlug

@Composable
internal fun DesktopSiteLinkInputScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    var link by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack, modifier = Modifier.testTag("siteLinkInputBack")) { Text(stringResource(Res.string.desktop_back)) }
            Text(stringResource(Res.string.desktop_site_link_title), style = MaterialTheme.typography.headlineSmall)
        }
    }) {
        Column(modifier = Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.desktop_site_link_hint))
            OutlinedTextField(
                value = link,
                onValueChange = { link = it; invalid = false },
                modifier = Modifier.fillMaxWidth().testTag("siteLinkInput"),
                label = { Text(stringResource(Res.string.desktop_site_link_label)) },
                singleLine = true,
                isError = invalid,
            )
            if (invalid) Text(stringResource(Res.string.desktop_site_link_invalid), color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    val slug = desktopAnimeSiteSlug(link)
                    if (slug == null) invalid = true else onOpen(slug)
                },
                enabled = link.isNotBlank(),
                modifier = Modifier.testTag("siteLinkOpen"),
            ) { Text(stringResource(Res.string.desktop_site_link_open)) }
        }
    }
}

@Composable
internal fun DesktopSiteLinkResolvingScreen(state: DetailsSiteLinkState.State, onEvent: (DetailsSiteLinkState.Event) -> Unit) {
    BaseDesktopScreen(
        isLoading = !state.isFailed,
        error = if (state.isFailed) stringResource(Res.string.desktop_site_link_error) else null,
        onRetry = { onEvent(DetailsSiteLinkState.Event.RetrySelected) },
        retryTag = "siteLinkRetry",
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(DetailsSiteLinkState.Event.BackSelected) }, modifier = Modifier.testTag("siteLinkBack")) { Text(stringResource(Res.string.desktop_back)) }
                Text(stringResource(Res.string.desktop_site_link_title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {}
}
