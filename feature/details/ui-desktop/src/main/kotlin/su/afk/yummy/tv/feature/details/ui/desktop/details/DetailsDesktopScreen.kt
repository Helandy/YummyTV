package su.afk.yummy.tv.feature.details.ui.desktop.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopBlurredBackdrop
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.action_copied
import su.afk.yummy.tv.core.designsystem.desktop.action_copy_link
import su.afk.yummy.tv.core.designsystem.desktop.action_hints
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_new_search
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view.DesktopScreenshot
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsHeroBanner
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsSectionAction
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsVideoSection
import su.afk.yummy.tv.feature.details.ui.desktop.view.EpisodeShortcuts

@Composable
fun DetailsDesktopScreen(
    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val details = state.details
    val displayTitle = details?.title.orEmpty()
    val displayPoster = details?.poster?.big ?: details?.poster?.medium ?: details?.poster?.small
    val backdropUrl = state.screenshots.firstOrNull { !it.url.isNullOrBlank() }?.url ?: displayPoster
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed размытый фон из постера/скриншота как в TV
        DesktopBlurredBackdrop(imageUrl = backdropUrl)

        Column(modifier = Modifier.fillMaxSize()) {
            // Компактная плавающая верхняя панель с иконками вместо 5 TextButton
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(DetailsState.Event.BackSelected) },
                    size = 40.dp,
                    modifier = Modifier.testTag("back"),
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                notice?.let { msg ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(msg),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                DesktopSquareIconButton(
                    icon = DesktopIcons.Refresh,
                    contentDescription = stringResource(Res.string.community_refresh),
                    onClick = { onEvent(DetailsState.Event.RefreshSelected) },
                    size = 40.dp,
                    modifier = Modifier.testTag("detailsRefresh"),
                )
                DesktopSquareIconButton(
                    icon = DesktopIcons.Search,
                    contentDescription = stringResource(DetailsRes.string.details_new_search),
                    onClick = { onEvent(DetailsState.Event.NewSearchSelected) },
                    size = 40.dp,
                    modifier = Modifier.testTag("detailsSearch"),
                )
                DesktopSquareIconButton(
                    icon = DesktopIcons.Dice,
                    contentDescription = stringResource(DetailsRes.string.details_random_anime),
                    onClick = { onEvent(DetailsState.Event.RandomAnimeSelected) },
                    size = 40.dp,
                    modifier = Modifier.testTag("detailsRandom"),
                )
                DesktopSquareIconButton(
                    icon = DesktopIcons.Copy,
                    contentDescription = stringResource(Res.string.action_copy_link),
                    enabled = details != null,
                    onClick = { onEvent(DetailsState.Event.ShareSelected) },
                    size = 40.dp,
                    modifier = Modifier.testTag("copyTitleLink"),
                )
                if (!state.isSignedIn) {
                    DesktopTonalPill(
                        text = stringResource(Res.string.account_sign_in),
                        icon = DesktopIcons.Account,
                        onClick = { onEvent(DetailsState.Event.SignInSelected) },
                        height = 40.dp,
                        modifier = Modifier.testTag("detailsLogin"),
                    )
                }
            }

            if (state.isLoading || state.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .testTag("detailsList")
                        .fillMaxSize()
                        .padding(end = 10.dp),
                    contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    if (state.error != null) {
                        item(key = "error") {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            ) {
                                Text(
                                    text = stringResource(Res.string.desktop_error),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (state.showSectionsHint) {
                        item(key = "hint") {
                            DesktopTonalPill(
                                text = stringResource(Res.string.action_hints) + " ×",
                                onClick = { onEvent(DetailsState.Event.SectionsHintDismissed) },
                                height = 34.dp,
                                modifier = Modifier.testTag("hideSectionHint"),
                            )
                        }
                    }

                    item(key = "hero") {
                        DetailsHeroBanner(
                            details = details,
                            state = state,
                            displayTitle = displayTitle,
                            displayPoster = displayPoster,
                            onEvent = onEvent,
                            modifier = Modifier.widthIn(max = 1280.dp),
                        )
                    }

                    item(key = "episode_shortcuts") {
                        EpisodeShortcuts(state = state, onEvent = onEvent)
                    }

                    orderedSections.forEach { section ->
                        when (section) {
                            DetailsSectionKind.VIDEO -> item(key = "section_video") {
                                DetailsVideoSection(onEvent)
                            }

                            DetailsSectionKind.SCREENSHOTS -> {
                                if (state.screenshots.any { !it.url.isNullOrBlank() }) {
                                    item(key = "section_screenshots") {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            DesktopSectionHeader(
                                                title = stringResource(Res.string.details_screenshots),
                                                action = {
                                                    TextButton(
                                                        onClick = { onEvent(DetailsState.Event.ScreenshotsSelected) },
                                                        modifier = Modifier.testTag("openScreenshots"),
                                                    ) {
                                                        Text(
                                                            text = stringResource(Res.string.details_screenshots),
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                },
                                            )
                                            DesktopHorizontalCarousel {
                                                itemsIndexed(state.screenshots) { index, screenshot ->
                                                    if (!screenshot.url.isNullOrBlank()) {
                                                        DesktopScreenshot(
                                                            screenshot = screenshot,
                                                            contentDescription = stringResource(Res.string.details_screenshots),
                                                            modifier = Modifier
                                                                .width(248.dp)
                                                                .aspectRatio(16f / 9f)
                                                                .clip(MaterialTheme.shapes.medium)
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .clickable { onEvent(DetailsState.Event.ScreenshotSelected(index)) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            DetailsSectionKind.DESCRIPTION -> item(key = "section_description") {
                                details?.description?.takeIf { it.isNotBlank() }?.let { description ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                                        modifier = Modifier.widthIn(max = 920.dp),
                                    ) {
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        )
                                    }
                                }
                            }

                            else -> item(key = "section_${section.name}") {
                                if (details != null) {
                                    DetailsSectionAction(section = section, details = details, onEvent = onEvent)
                                }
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
}
