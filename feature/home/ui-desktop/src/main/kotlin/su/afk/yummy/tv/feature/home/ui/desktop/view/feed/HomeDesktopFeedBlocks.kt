package su.afk.yummy.tv.feature.home.ui.desktop.view.feed

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopContinueWatchingCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_hide_recommendation
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home_remove_continue
import su.afk.yummy.tv.core.designsystem.desktop.desktop_recommendations_all
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSection
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.resources.home_section_my_new_episodes
import su.afk.yummy.tv.feature.home.ui.desktop.utils.formatContinueTime
import su.afk.yummy.tv.feature.home.resources.Res as HomeRes

@Composable
internal fun HomeDesktopContinueWatchingRow(
    entries: List<HomeContinueWatchingItem>,
    onEvent: (HomeState.Event) -> Unit,
) {
    val removeContinueLabel = stringResource(Res.string.desktop_home_remove_continue)
    val episodeWord = stringResource(Res.string.desktop_episode)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DesktopSectionHeader(
            title = stringResource(Res.string.desktop_continue_watching),
        )
        DesktopHorizontalCarousel {
            items(entries, key = { "cw_${it.animeId}" }) { entry ->
                val posterUrl = entry.poster?.big ?: entry.poster?.medium ?: entry.poster?.small
                val thumbnail = remember(entry.animeId, entry.episode, entry.screenshotUrl, entry.episodeUrl) {
                    episodeThumbnailOf(
                        animeId = entry.animeId,
                        episode = entry.episode,
                        screenshotUrl = entry.screenshotUrl,
                        episodeUrl = entry.episodeUrl,
                    ).takeIf { it.isResolvable }
                }
                val progress = if (entry.durationMs > 0L) {
                    (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val epLabel = if (entry.episode.isNotBlank()) "$episodeWord ${entry.episode}" else ""
                ContextMenuArea(items = {
                    listOf(
                        ContextMenuItem(removeContinueLabel) {
                            onEvent(HomeState.Event.ContinueWatchingRemoveRequested(entry))
                        },
                    )
                }) {
                    DesktopContinueWatchingCard(
                        title = entry.animeTitle,
                        imageUrl = posterUrl,
                        imageModel = thumbnail,
                        episodeLabel = epLabel,
                        timingLabel = formatContinueTime(entry.positionMs, entry.durationMs),
                        progress = progress,
                        onClick = { onEvent(HomeState.Event.ContinueWatchingSelected(entry)) },
                        modifier = Modifier.testTag("title_${entry.animeId}"),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeDesktopSectionRow(
    section: HomeFeedSection,
    animeItems: List<HomeFeedItem>,
    cardSize: Int,
    pendingRecommendationIds: Set<Int>,
    onOpenItem: (HomeFeedItem) -> Unit,
    onEvent: (HomeState.Event) -> Unit,
) {
    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)
    val hideRecommendationLabel = stringResource(Res.string.desktop_home_hide_recommendation)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DesktopSectionHeader(
            title = if (section.type == HomeFeedSectionType.MY_NEW_EPISODES) {
                stringResource(HomeRes.string.home_section_my_new_episodes)
            } else {
                section.title
            },
            action = if (section.type == HomeFeedSectionType.RECOMMENDATIONS) {
                {
                    TextButton(
                        onClick = { onEvent(HomeState.Event.RecommendationsCatalogSelected) },
                        modifier = Modifier.testTag("allRecommendations"),
                    ) {
                        Text(
                            text = stringResource(Res.string.desktop_recommendations_all),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                null
            },
        )
        DesktopHorizontalCarousel {
            items(animeItems, key = { "${section.type.name}_${it.id}" }) { item ->
                val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                val yearStr = item.year?.toString().orEmpty()
                ContextMenuArea(items = {
                    buildList {
                        add(ContextMenuItem(detailsLabel) { onOpenItem(item) })
                        add(
                            ContextMenuItem(findSimilarLabel) {
                                onEvent(HomeState.Event.SimilarSearchSelected(item.title))
                            },
                        )
                        if (section.type == HomeFeedSectionType.RECOMMENDATIONS &&
                            item.id !in pendingRecommendationIds
                        ) {
                            add(
                                ContextMenuItem(hideRecommendationLabel) {
                                    onEvent(HomeState.Event.RecommendationHideRequested(item.id))
                                },
                            )
                        }
                    }
                }) {
                    DesktopPosterCard(
                        title = item.title,
                        posterUrl = posterUrl,
                        year = yearStr,
                        rating = item.rating,
                        type = null,
                        episodesLabel = item.episodeNumber?.toString(),
                        onClick = { onOpenItem(item) },
                        modifier = Modifier
                            .width(cardSize.dp)
                            .testTag("title_${item.id}"),
                    )
                }
            }
        }
    }
}
