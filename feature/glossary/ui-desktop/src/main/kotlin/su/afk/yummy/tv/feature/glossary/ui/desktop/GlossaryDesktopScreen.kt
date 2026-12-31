package su.afk.yummy.tv.feature.glossary.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun GlossaryDesktopScreen(
    state: GlossaryState.State,
    effect: Flow<GlossaryState.Effect>,
    onEvent: (GlossaryState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val texts = GLOSSARY_ENTRIES.map { entry ->
        GlossaryEntryText(
            entry.key,
            entry.category,
            stringResource(entry.term),
            stringResource(entry.aliases),
            stringResource(entry.definition),
        )
    }
    val groups = texts.filterByQuery(state.query).groupByCategory()
    val uri = LocalUriHandler.current
    var openFailed by remember { mutableStateOf(false) }

    BaseDesktopScreen(
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(DesktopRes.string.desktop_back),
                    onClick = { onEvent(GlossaryState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("glossaryBack"),
                )
                Text(
                    text = stringResource(Res.string.glossary_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = { onEvent(GlossaryState.Event.QueryChanged(it)) },
                placeholder = { Text(stringResource(Res.string.glossary_search_hint)) },
                leadingIcon = {
                    Icon(DesktopIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth().testTag("glossarySearch"),
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 880.dp).fillMaxSize().padding(end = 10.dp).testTag("glossaryList"),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (groups.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.glossary_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                groups.forEach { (category, entries) ->
                    val collapsed = state.query.isBlank() && category in state.collapsedCategories
                    item(key = "category_${category.name}") {
                        DesktopSectionHeader(
                            title = "${stringResource(category.title)} (${entries.size})",
                            modifier = Modifier.padding(top = 8.dp),
                            action = {
                                TextButton(
                                    onClick = { onEvent(GlossaryState.Event.CategoryToggled(category)) },
                                    modifier = Modifier.testTag("glossaryCategory_${category.name}"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (collapsed) {
                                                Res.string.glossary_category_expand
                                            } else {
                                                Res.string.glossary_category_collapse
                                            },
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                        )
                    }
                    if (!collapsed) {
                        items(entries, key = { "entry_${it.key}" }) { entry ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = entry.term,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (entry.aliases.isNotBlank()) {
                                        Text(
                                            text = entry.aliases,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = entry.definition,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.glossary_suggest_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DesktopPrimaryPill(
                            text = stringResource(Res.string.glossary_open_telegram),
                            icon = DesktopIcons.Chat,
                            onClick = {
                                openFailed = try {
                                    uri.openUri(COMMUNITY_TELEGRAM_URL)
                                    false
                                } catch (_: Exception) {
                                    true
                                }
                            },
                            modifier = Modifier.testTag("glossarySuggest"),
                        )
                        if (openFailed) {
                            Text(
                                stringResource(DesktopRes.string.desktop_error),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
