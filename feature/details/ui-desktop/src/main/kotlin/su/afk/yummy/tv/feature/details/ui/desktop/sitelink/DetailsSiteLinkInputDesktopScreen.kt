package su.afk.yummy.tv.feature.details.ui.desktop.sitelink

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_invalid
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_label
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_open
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_title
import su.afk.yummy.tv.feature.details.sitelink.SiteLinkInputState

@Composable
fun DetailsSiteLinkInputDesktopScreen(
    state: SiteLinkInputState.State,
    effect: Flow<SiteLinkInputState.Effect>,
    onEvent: (SiteLinkInputState.Event) -> Unit,
) {
    val (link, invalid) = state
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = {
                onEvent(SiteLinkInputState.Event.BackSelected)
            }, modifier = Modifier.testTag("siteLinkInputBack")) { Text(stringResource(Res.string.desktop_back)) }
            Text(stringResource(Res.string.desktop_site_link_title), style = MaterialTheme.typography.headlineSmall)
        }
    }) {
        Column(modifier = Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.desktop_site_link_hint))
            OutlinedTextField(
                value = link,
                onValueChange = { onEvent(SiteLinkInputState.Event.LinkChanged(it)) },
                modifier = Modifier.fillMaxWidth().testTag("siteLinkInput"),
                label = { Text(stringResource(Res.string.desktop_site_link_label)) },
                singleLine = true,
                isError = invalid,
            )
            if (invalid) {
                Text(
                    stringResource(Res.string.desktop_site_link_invalid),
                    modifier = Modifier.testTag("siteLinkInvalid"),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = { onEvent(SiteLinkInputState.Event.OpenSelected) },
                enabled = link.isNotBlank(),
                modifier = Modifier.testTag("siteLinkOpen"),
            ) { Text(stringResource(Res.string.desktop_site_link_open)) }
        }
    }
}
