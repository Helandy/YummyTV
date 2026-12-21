package su.afk.yummy.tv.feature.glossary.ui.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.glossary.GlossaryState
import su.afk.yummy.tv.feature.glossary.model.GlossaryEntryText
import su.afk.yummy.tv.feature.glossary.model.title
import su.afk.yummy.tv.feature.glossary.resources.Res
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_collapse
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_expand
import su.afk.yummy.tv.feature.glossary.resources.glossary_empty
import su.afk.yummy.tv.feature.glossary.resources.glossary_open_telegram
import su.afk.yummy.tv.feature.glossary.resources.glossary_search_hint
import su.afk.yummy.tv.feature.glossary.resources.glossary_suggest_hint
import su.afk.yummy.tv.feature.glossary.resources.glossary_title
import su.afk.yummy.tv.feature.glossary.utils.GLOSSARY_ENTRIES
import su.afk.yummy.tv.feature.glossary.utils.filterByQuery
import su.afk.yummy.tv.feature.glossary.utils.groupByCategory

@Composable
fun GlossaryDesktopScreen(
    state: GlossaryState.State,
    effect: Flow<GlossaryState.Effect>,
    onEvent: (GlossaryState.Event) -> Unit,
) {
    // Resolve resources in composition so changing language recomputes the searchable texts.
    val texts = GLOSSARY_ENTRIES.map { entry ->
        GlossaryEntryText(entry.key, entry.category, stringResource(entry.term), stringResource(entry.aliases), stringResource(entry.definition))
    }
    val groups = texts.filterByQuery(state.query).groupByCategory()
    val uri = LocalUriHandler.current
    var openFailed by remember { mutableStateOf(false) }
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { onEvent(GlossaryState.Event.BackSelected) }, modifier = Modifier.testTag("glossaryBack")) {
                Text(stringResource(DesktopRes.string.desktop_back))
            }
            Text(stringResource(Res.string.glossary_title), style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = { onEvent(GlossaryState.Event.QueryChanged(it)) },
            label = { Text(stringResource(Res.string.glossary_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("glossarySearch"),
        )
    }) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("glossaryList"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (groups.isEmpty()) item { Text(stringResource(Res.string.glossary_empty)) }
            groups.forEach { (category, entries) ->
                val collapsed = state.query.isBlank() && category in state.collapsedCategories
                item(key = "category_${category.name}") {
                    TextButton(
                        onClick = { onEvent(GlossaryState.Event.CategoryToggled(category)) },
                        modifier = Modifier.fillMaxWidth().testTag("glossaryCategory_${category.name}"),
                    ) {
                        Text("${stringResource(category.title)} (${entries.size})", modifier = Modifier.weight(1f))
                        Text(stringResource(if (collapsed) Res.string.glossary_category_expand else Res.string.glossary_category_collapse))
                    }
                }
                if (!collapsed) items(entries, key = { "entry_${it.key}" }) { entry ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(entry.term, style = MaterialTheme.typography.titleMedium)
                            if (entry.aliases.isNotBlank()) Text(entry.aliases, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(entry.definition)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.glossary_suggest_hint))
                    Button(onClick = { openFailed = try { uri.openUri(COMMUNITY_TELEGRAM_URL); false } catch (_: Exception) { true } }, modifier = Modifier.testTag("glossarySuggest")) {
                        Text(stringResource(Res.string.glossary_open_telegram))
                    }
                    if (openFailed) Text(stringResource(DesktopRes.string.desktop_error), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
