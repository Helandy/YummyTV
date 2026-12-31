package su.afk.yummy.tv.feature.details.ui.desktop.details

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopBlurredBackdrop
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.action_copied
import su.afk.yummy.tv.core.designsystem.desktop.action_hints
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.desktop.view.DetailsHeroBanner
import su.afk.yummy.tv.feature.details.ui.desktop.view.sections.DetailsDesktopFloatingBar
import su.afk.yummy.tv.feature.details.ui.desktop.view.sections.detailsDesktopFeedSections
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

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
    val showHeroChips = !state.minimalDetails && DetailsSectionKind.INFO in state.sections
    val showHeroDescription = !state.minimalDetails && DetailsSectionKind.DESCRIPTION in state.sections
    val feedSections = state.sections.filter { section ->
        when (section) {
            DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION -> false
            DetailsSectionKind.SCREENSHOTS -> !state.minimalDetails && state.screenshots.any { !it.url.isNullOrBlank() }
            else -> true
        }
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

    LaunchedEffect(listState, details?.id) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 }
            .distinctUntilChanged()
            .collect { scrolled ->
                if (scrolled) onEvent(DetailsState.Event.CollectionsSectionVisible)
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed размытый фон постера на весь экран (как в TV `DetailsBody`)
        DesktopBlurredBackdrop(imageUrl = backdropUrl)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .testTag("detailsList")
                .fillMaxSize()
                .padding(end = 10.dp),
            contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 64.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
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
                    showChips = showHeroChips,
                    showDescription = showHeroDescription,
                    onEvent = onEvent,
                )
            }

            detailsDesktopFeedSections(
                feedSections = feedSections,
                state = state,
                details = details,
                displayPoster = displayPoster,
                onEvent = onEvent,
            )
        }

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        )

        // Минималистичные полупрозрачные плавающие кнопки навигации поверх размытого фона
        DetailsDesktopFloatingBar(
            hasDetails = details != null,
            isSignedIn = state.isSignedIn,
            notice = notice,
            onEvent = onEvent,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (state.isLoading || state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
