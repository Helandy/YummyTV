package su.afk.yummy.tv.feature.library.ui.desktop.view.bar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removal_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_update_error
import su.afk.yummy.tv.core.designsystem.desktop.library_refresh
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
import su.afk.yummy.tv.feature.library.ui.desktop.utils.accentColor
import su.afk.yummy.tv.feature.library.ui.desktop.utils.labelRes
import su.afk.yummy.tv.feature.library.resources.Res as LibraryRes

@Composable
internal fun LibraryDesktopTopBar(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    historyCount: Int,
    hasError: Boolean,
    isLoading: Boolean,
    noticeText: String?,
    onEvent: (LibraryState.Event) -> Unit,
) {
    // TV-стиль: верхняя полоса вкладок с иконкой, счётчиком и акцентным подчёркиванием + кнопки действий справа
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.tabs.forEach { tab ->
                val count = when (tab) {
                    LibraryTab.CONTINUE_WATCHING -> state.continueWatching.size
                    LibraryTab.HISTORY -> historyCount
                    else -> state.tabItems[tab]?.size ?: 0
                }
                LibraryTabItem(
                    tab = tab,
                    count = count,
                    selected = selectedTab == tab,
                    onClick = { onEvent(LibraryState.Event.TabSelected(tab)) },
                )
            }
        }
        DesktopTonalPill(
            text = stringResource(LibraryRes.string.library_transfer_title),
            onClick = { onEvent(LibraryState.Event.ListTransferSelected) },
            height = 40.dp,
            modifier = Modifier.testTag("libraryListTransfer"),
        )
        if (!hasError && !isLoading) {
            DesktopSquareIconButton(
                icon = DesktopIcons.Refresh,
                contentDescription = stringResource(Res.string.library_refresh),
                onClick = { onEvent(LibraryState.Event.RefreshRequested) },
                size = 40.dp,
                modifier = Modifier.testTag("libraryRefresh"),
            )
        }
    }

    if (selectedTab != LibraryTab.HISTORY && selectedTab != LibraryTab.CONTINUE_WATCHING) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(LibrarySort.ADDED_DATE, LibrarySort.TITLE, LibrarySort.RATING).forEach { sortOption ->
                DesktopFilterPill(
                    text = stringResource(sortOption.labelRes()),
                    selected = state.sort == sortOption,
                    onClick = { onEvent(LibraryState.Event.SortSelected(sortOption)) },
                )
            }
            DesktopFilterPill(
                text = stringResource(
                    if (state.sortDirection == LibrarySortDirection.ASC) {
                        Res.string.catalog_sort_asc
                    } else {
                        Res.string.catalog_sort_desc
                    },
                ),
                selected = state.sortDirection == LibrarySortDirection.ASC,
                onClick = { onEvent(LibraryState.Event.SortDirectionToggled) },
            )
        }
    }

    if (noticeText != null) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = noticeText,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp).testTag("libraryNotice"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
    if (state.localRemovalError != null) {
        Text(
            text = stringResource(Res.string.desktop_library_removal_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("libraryRemovalError"),
        )
    }
    if (state.remoteError != null && !hasError) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.desktop_library_update_error),
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = { onEvent(LibraryState.Event.RetrySelected) }) {
                Text(stringResource(Res.string.library_refresh))
            }
        }
    }
}

@Composable
private fun LibraryTabItem(
    tab: LibraryTab,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val accent = tab.accentColor()
    val textColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onBackground
            hovered -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(140),
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("library_${tab.name.lowercase()}")
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            if (count > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = count.toString(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            text = stringResource(tab.labelRes()),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        )
    }
}
