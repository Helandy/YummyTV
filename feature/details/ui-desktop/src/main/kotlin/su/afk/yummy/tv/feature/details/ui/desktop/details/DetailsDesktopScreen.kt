package su.afk.yummy.tv.feature.details.ui.desktop.details

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import su.afk.yummy.tv.feature.details.ui.desktop.view.EpisodeShortcuts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.action_copied
import su.afk.yummy.tv.core.designsystem.desktop.action_copy_link
import su.afk.yummy.tv.core.designsystem.desktop.action_hints
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view.DesktopScreenshot
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsLibraryBar
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsSectionAction
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsVideoSection
import su.afk.yummy.tv.feature.details.ui.desktop.view.MetaBadge
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_new_search
import su.afk.yummy.tv.feature.details.resources.details_random_anime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailsDesktopScreen(
    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val wide = LocalDesktopWideWindow.current
    val listState = rememberLazyListState()
    val details = state.details
    val displayTitle = details?.title.orEmpty()
    val displayPoster = details?.poster?.big ?: details?.poster?.medium ?: details?.poster?.small
    val orderedSections = state.sections.filter {
        (!state.minimalDetails || it !in setOf(DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION, DetailsSectionKind.SCREENSHOTS)) &&
            (it != DetailsSectionKind.SCREENSHOTS || state.screenshots.any { frame -> !frame.url.isNullOrBlank() })
    }
    var notice by remember(details?.id) { mutableStateOf<StringResource?>(null) }
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is DetailsState.Effect.ShareAnime -> {
                    notice = runCatching {
                        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(action.url), null)
                        Res.string.action_copied
                    }.getOrDefault(Res.string.desktop_error)
                }
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = { onEvent(DetailsState.Event.BackSelected) },
                    modifier = Modifier.testTag("back"),
                ) {
                    Icon(DesktopIcons.Back, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = { onEvent(DetailsState.Event.RefreshSelected) }, modifier = Modifier.testTag("detailsRefresh")) {
                    Text(stringResource(Res.string.community_refresh))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.NewSearchSelected) }, modifier = Modifier.testTag("detailsSearch")) {
                    Text(stringResource(DetailsRes.string.details_new_search))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.RandomAnimeSelected) }, modifier = Modifier.testTag("detailsRandom")) {
                    Text(stringResource(DetailsRes.string.details_random_anime))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.ShareSelected) }, enabled = details != null, modifier = Modifier.testTag("copyTitleLink")) {
                    Text(stringResource(Res.string.action_copy_link))
                }
                if (!state.isSignedIn) TextButton(onClick = { onEvent(DetailsState.Event.SignInSelected) }, modifier = Modifier.testTag("detailsLogin")) {
                    Text(stringResource(Res.string.account_sign_in))
                }
            }
            if (state.showSectionsHint) TextButton(
                onClick = { onEvent(DetailsState.Event.SectionsHintDismissed) },
                modifier = Modifier.testTag("hideSectionHint"),
            ) { Text(stringResource(Res.string.action_hints) + " ×") }
            notice?.let { Text(stringResource(it)) }
            if (state.error != null) {
                Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
            }
            if (state.isLoading || state.isRefreshing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val split = maxWidth >= 1120.dp
            val sectionsState = rememberLazyListState()
            val sections: LazyListScope.() -> Unit = {
                orderedSections.forEach { section ->
                    when (section) {
                        DetailsSectionKind.VIDEO -> item { DetailsVideoSection(onEvent) }

                        DetailsSectionKind.SCREENSHOTS -> {
                            if (state.screenshots.any { !it.url.isNullOrBlank() }) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onEvent(DetailsState.Event.ScreenshotsSelected) }, modifier = Modifier.testTag("openScreenshots")) {
                                            Text(stringResource(Res.string.details_screenshots), style = MaterialTheme.typography.titleLarge)
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(state.screenshots) { index, screenshot ->
                                                if (!screenshot.url.isNullOrBlank()) {
                                                    DesktopScreenshot(
                                                        screenshot = screenshot,
                                                        contentDescription = stringResource(Res.string.details_screenshots),
                                                        modifier = Modifier.width(180.dp).aspectRatio(16f / 9f)
                                                            .clip(MaterialTheme.shapes.medium)
                                                            .clickable { onEvent(DetailsState.Event.ScreenshotSelected(index)) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        DetailsSectionKind.DESCRIPTION -> item {
                            details?.description?.takeIf { it.isNotBlank() }?.let { Text(it, modifier = Modifier.widthIn(max = 740.dp)) }
                        }

                        else -> item {
                            if (details != null) DetailsSectionAction(section, details, onEvent)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.testTag("detailsList").fillMaxSize().padding(end = 12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                ) {
                                    AsyncImage(
                                        model = displayPoster,
                                        contentDescription = displayTitle,
                                        modifier = Modifier
                                            .width(if (split) 156.dp else if (wide) 210.dp else 136.dp)
                                            .aspectRatio(0.68f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable(enabled = details?.poster != null) { onEvent(DetailsState.Event.PosterClicked) },
                                        contentScale = ContentScale.Crop,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            details?.rating?.average?.takeIf { it > 0.0 }?.let { score ->
                                                val bg = when {
                                                    score >= 8.0 -> YummySemanticColors.ScoreHigh
                                                    score >= 5.0 -> YummySemanticColors.ScoreMid
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                                MetaBadge(
                                                    text = "★ ${String.format(Locale.US, "%.1f", score)}",
                                                    containerColor = bg,
                                                    contentColor = YummySemanticColors.OnScoreBadge,
                                                )
                                            }
                                            details?.year?.takeIf { it > 0 }?.let { MetaBadge(it.toString()) }
                                            details?.type?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                                            details?.status?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                                            details?.episodes?.let { ep ->
                                                val label = listOfNotNull(ep.aired, ep.count).joinToString(" / ")
                                                if (label.isNotBlank()) {
                                                    MetaBadge("${stringResource(Res.string.desktop_episodes)}: $label")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            DetailsLibraryBar(
                                details = details,
                                state = state,
                                onEvent = onEvent,
                            )
                        }

                        item {
                            EpisodeShortcuts(state, onEvent)
                        }
                        if (!split) sections()
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(listState),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    )
                }
                if (split) {
                    Box(Modifier.weight(1f)) {
                        LazyColumn(
                            state = sectionsState,
                            modifier = Modifier.fillMaxSize().padding(end = 12.dp).testTag("detailsSections"),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            content = sections,
                        )
                        VerticalScrollbar(
                            adapter = rememberScrollbarAdapter(sectionsState),
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}
