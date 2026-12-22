package su.afk.yummy.tv.feature.pages.ui.desktop

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.domain.pages.model.SitePageType
import su.afk.yummy.tv.feature.pages.SitePagesState
import su.afk.yummy.tv.feature.pages.ui.desktop.utils.desktopTitle

@Composable
fun SitePagesDesktopScreen(
    state: SitePagesState.State,
    effect: Flow<SitePagesState.Effect>,
    onEvent: (SitePagesState.Event) -> Unit,
) {
    val page = state.page
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    BaseDesktopScreen(
        modifier = Modifier.onPreviewKeyEvent { event ->
            if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                onEvent(SitePagesState.Event.BackSelected)
                true
            } else false
        }.focusRequester(focus).focusable(),
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(SitePagesState.Event.BackSelected) }, modifier = Modifier.testTag("sitePagesBack")) {
                    Text(stringResource(Res.string.desktop_back))
                }
                val heading = state.selectedType?.desktopTitle() ?: Res.string.site_pages_title
                Text(stringResource(heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        },
    ) {
        when {
            state.selectedType == null -> LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("sitePagesList"),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(SitePageType.entries, key = { it.apiValue }) { type ->
                    TextButton(
                        onClick = { onEvent(SitePagesState.Event.PageSelected(type)) },
                        modifier = Modifier.fillMaxWidth().testTag("sitePage_${type.apiValue}"),
                    ) { Text(stringResource(type.desktopTitle()), modifier = Modifier.weight(1f)) }
                }
            }
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            page != null -> LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("sitePageText"),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) { item { Text(page.text, modifier = Modifier.padding(12.dp)) } }
            else -> androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.site_page_fallback))
                Button(onClick = { onEvent(SitePagesState.Event.RetrySelected) }, modifier = Modifier.testTag("sitePagesRetry")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
        }
    }
}
