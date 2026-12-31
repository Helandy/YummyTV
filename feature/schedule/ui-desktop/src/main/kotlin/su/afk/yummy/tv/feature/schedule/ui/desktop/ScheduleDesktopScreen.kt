package su.afk.yummy.tv.feature.schedule.ui.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_schedule
import su.afk.yummy.tv.core.designsystem.desktop.schedule_only_in_library
import su.afk.yummy.tv.core.designsystem.desktop.schedule_refresh
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.feature.schedule.ScheduleState
import su.afk.yummy.tv.feature.schedule.model.ScheduleDayUi
import su.afk.yummy.tv.feature.schedule.ui.desktop.utils.formatClockTime
import su.afk.yummy.tv.feature.schedule.ui.desktop.utils.subtitle

/**
 * Расписание релизов в стиле TV (`schedule.webp`):
 * сверху — карточка «В библиотеке» + карточки дней недели со счётчиком и акцентным подчёркиванием,
 * ниже — широкие строки с постером, названием, зелёным статусом выхода и крупным временем справа.
 */
@Composable
fun ScheduleDesktopScreen(
    state: ScheduleState.State,
    effect: Flow<ScheduleState.Effect>,
    onEvent: (ScheduleState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val dayGroups = state.tvSchedule.dayGroups
    val selectedGroup = state.tvSchedule.selectedGroup
    val hasTimeline = dayGroups.isNotEmpty()
    val episodeWord = stringResource(Res.string.desktop_episode)

    BaseDesktopScreen(
        isLoading = state.isLoading && state.days.isEmpty() && !hasTimeline,
        isEmpty = !state.isLoading && state.days.isEmpty() && !hasTimeline && state.error == null,
        error = if (state.error != null && state.days.isEmpty() && !hasTimeline) {
            stringResource(Res.string.desktop_error)
        } else {
            null
        },
        onRetry = { onEvent(ScheduleState.Event.RetrySelected) },
        retryTag = "scheduleRetry",
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Кнопка-карточка «В библиотеке» как в TV `schedule.webp`
                    ScheduleLibraryChip(
                        selected = state.onlyInLibrary,
                        onClick = { onEvent(ScheduleState.Event.InLibraryFilterToggled) },
                    )

                    if (hasTimeline) {
                        dayGroups.forEach { dayItem ->
                            ScheduleDayCard(
                                day = dayItem,
                                selected = selectedGroup?.epochDay == dayItem.epochDay,
                                onClick = { onEvent(ScheduleState.Event.DateSelected(dayItem.epochDay)) },
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(Res.string.desktop_schedule),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                DesktopSquareIconButton(
                    icon = DesktopIcons.Refresh,
                    contentDescription = stringResource(Res.string.schedule_refresh),
                    enabled = !state.isLoading && !state.isRefreshing,
                    onClick = { onEvent(ScheduleState.Event.RefreshRequested) },
                    size = 48.dp,
                    modifier = Modifier.testTag("scheduleRefresh"),
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (hasTimeline && selectedGroup != null) {
                    items(selectedGroup.items, key = { it.focusKey }) { release ->
                        val item = release.item
                        val posterUrl = item.poster?.medium ?: item.poster?.big ?: item.poster?.small
                        val timeLabel = formatClockTime(release.epochSeconds)
                        val statusText = buildString {
                            if (release.episode > 0) {
                                append("$episodeWord ${release.episode}")
                            }
                            val extra = item.subtitle()
                            if (extra.isNotBlank() && isEmpty()) {
                                append(extra)
                            }
                        }
                        ScheduleReleaseRow(
                            title = item.title,
                            posterUrl = posterUrl,
                            subtitle = statusText,
                            timeLabel = timeLabel,
                            aired = release.aired,
                            onClick = { onEvent(ScheduleState.Event.AnimeSelected(item.animeId)) },
                            modifier = Modifier.testTag("schedule_${item.animeId}"),
                        )
                    }
                } else {
                    state.days.forEach { day ->
                        item(key = "day_${day.title}") {
                            DesktopSectionHeader(
                                title = day.title.ifBlank { stringResource(Res.string.desktop_schedule) },
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            )
                        }
                        items(day.items, key = { "${day.title}_${it.animeId}" }) { item ->
                            val posterUrl = item.poster?.medium ?: item.poster?.big ?: item.poster?.small
                            val timeLabel = item.nextDateEpochSeconds?.let { formatClockTime(it) }.orEmpty()
                            ScheduleReleaseRow(
                                title = item.title,
                                posterUrl = posterUrl,
                                subtitle = item.subtitle(),
                                timeLabel = timeLabel,
                                aired = false,
                                onClick = { onEvent(ScheduleState.Event.AnimeSelected(item.animeId)) },
                                modifier = Modifier.testTag("schedule_${item.animeId}"),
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

@Composable
private fun ScheduleLibraryChip(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
    )

    Surface(
        modifier = Modifier
            .height(68.dp)
            .clip(MaterialTheme.shapes.medium)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("scheduleOnlyInLibrary")
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(if (selected || hovered) 1.5.dp else 0.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = DesktopIcons.Library,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(Res.string.schedule_only_in_library),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ScheduleDayCard(
    day: ScheduleDayUi,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    Surface(
        modifier = Modifier
            .widthIn(min = 84.dp)
            .height(68.dp)
            .clip(MaterialTheme.shapes.medium)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = when {
            selected -> MaterialTheme.colorScheme.surfaceContainerHighest
            hovered -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (day.isToday) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            if (day.items.isNotEmpty()) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = day.items.size.toString(),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = day.weekdayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(
                            alpha = 0.85f,
                        )
                    },
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun ScheduleReleaseRow(
    title: String,
    posterUrl: String?,
    subtitle: String,
    timeLabel: String,
    aired: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(140),
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            hovered -> MaterialTheme.colorScheme.surfaceContainerHigh
            aired -> YummySemanticColors.StatusCompleted.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(140),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            AsyncImage(
                model = posterUrl,
                contentDescription = title,
                modifier = Modifier
                    .size(width = 60.dp, height = 84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (aired) {
                            YummySemanticColors.StatusCompleted
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (timeLabel.isNotBlank()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (aired) {
                        YummySemanticColors.StatusCompleted
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}
