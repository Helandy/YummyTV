package su.afk.yummy.tv.feature.home.ui.mobile.view.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.mobile.MobileSectionHeader
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_error_status_hint
import su.afk.yummy.tv.feature.home.resources.home_error_status_url
import su.afk.yummy.tv.feature.home.resources.home_mobile_all
import su.afk.yummy.tv.feature.home.resources.home_mobile_more
import su.afk.yummy.tv.feature.home.resources.home_mobile_reviews
import su.afk.yummy.tv.feature.home.resources.home_mobile_schedule
import su.afk.yummy.tv.feature.home.resources.home_season_title
import su.afk.yummy.tv.feature.home.ui.mobile.view.ContinueWatchingSection
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeFeedSectionRow
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeHeroCarousel
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeQuickActionsSection
import su.afk.yummy.tv.feature.home.utils.toSectionType
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

@Composable
internal fun HomeMobileErrorContent(
    message: String,
    onRetry: () -> Unit,
    onOpenStatusUrl: (String) -> Unit,
) {
    val isOffline = LocalIsOffline.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MobileMessage(
            title = message,
            actionLabel = stringResource(DesignSystemRes.string.common_retry),
            onAction = onRetry,
            fillMaxSize = false,
        )
        if (!isOffline) {
            val statusUrl = stringResource(Res.string.home_error_status_url)
            TextButton(onClick = { onOpenStatusUrl(statusUrl) }) {
                Text(
                    text = stringResource(Res.string.home_error_status_hint, statusUrl),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

internal fun LazyListScope.homeMobileFeedBlocks(
    state: HomeState.State,
    onItemSelected: (HomeFeedItem) -> Unit,
    onRecommendationLongClick: (HomeFeedItem) -> Unit,
    onContinueWatchingLongClick: (HomeContinueWatchingItem) -> Unit,
    onEvent: (HomeState.Event) -> Unit,
) {
    val feed = state.feed
    state.blocks.forEach { kind ->
        when (kind) {
            HomeBlockKind.HERO -> {
                if (feed != null && feed.heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MobileSectionHeader(
                                title = stringResource(Res.string.home_season_title),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            HomeHeroCarousel(
                                items = feed.heroItems,
                                onItemSelected = onItemSelected,
                            )
                        }
                    }
                }
            }

            HomeBlockKind.CONTINUE_WATCHING -> {
                if (state.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        ContinueWatchingSection(
                            entries = state.continueWatching,
                            launchingAnimeId = state.launchingContinueWatchingAnimeId,
                            onEntrySelected = { onEvent(HomeState.Event.ContinueWatchingSelected(it)) },
                            onEntryLongClick = onContinueWatchingLongClick,
                        )
                    }
                }
            }

            HomeBlockKind.QUICK_ACTIONS -> {
                item(key = "quick_actions") {
                    HomeQuickActionsSection(
                        title = stringResource(Res.string.home_mobile_more),
                        scheduleTitle = stringResource(Res.string.home_mobile_schedule),
                        reviewsTitle = stringResource(Res.string.home_mobile_reviews),
                        onScheduleClick = { onEvent(HomeState.Event.ScheduleSelected) },
                        onReviewsClick = { onEvent(HomeState.Event.ReviewsSelected) },
                        modifier = Modifier.mobileContentMaxWidth(),
                    )
                }
            }

            else -> {
                val section = kind.toSectionType()
                    ?.let { type -> feed?.sections.orEmpty().firstOrNull { it.type == type } }
                    ?.takeIf { it.items.isNotEmpty() }
                if (section != null) {
                    item(key = "section_${section.type.name}") {
                        val isCollections = section.type == HomeFeedSectionType.COLLECTIONS
                        val isRecommendations = section.type == HomeFeedSectionType.RECOMMENDATIONS
                        val hasCatalog = isCollections || isRecommendations
                        HomeFeedSectionRow(
                            section = section,
                            onItemSelected = onItemSelected,
                            actionLabel = if (hasCatalog) stringResource(Res.string.home_mobile_all) else null,
                            onActionClick = when {
                                isCollections -> {
                                    { onEvent(HomeState.Event.CollectionsCatalogSelected) }
                                }

                                isRecommendations -> {
                                    { onEvent(HomeState.Event.RecommendationsCatalogSelected) }
                                }

                                else -> null
                            },
                            // Управлять видимостью можно только рекомендациями.
                            onItemLongClick = if (isRecommendations) onRecommendationLongClick else null,
                        )
                    }
                }
            }
        }
    }
}
