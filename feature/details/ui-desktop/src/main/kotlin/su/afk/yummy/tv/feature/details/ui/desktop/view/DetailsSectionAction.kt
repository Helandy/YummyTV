package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_collapse
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.designsystem.desktop.community_metadata
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_collections_button
import su.afk.yummy.tv.feature.details.resources.details_rating_button

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsSectionAction(
    section: DetailsSectionKind,
    details: AnimeDetails,
    onEvent: (DetailsState.Event) -> Unit,
) {
    var showMetadata by remember(details.id) { mutableStateOf(false) }
    val cardSize = LocalDesktopCardSize.current

    when (section) {
        DetailsSectionKind.INFO -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (details.studios.any { it.title.isNotBlank() } || details.genres.any { it.title.isNotBlank() }) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    details.studios.filter { it.title.isNotBlank() }.forEach { studio ->
                        val studioId = studio.id
                        if (studioId != null) {
                            DesktopTonalPill(
                                text = studio.title,
                                onClick = { onEvent(DetailsState.Event.StudioSelected(studioId, studio.url)) },
                                height = 34.dp,
                                modifier = Modifier.testTag("title_studio_${studio.id}"),
                            )
                        } else {
                            Text(studio.title, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    details.genres.filter { it.title.isNotBlank() }.forEach { genre ->
                        val genreId = genre.id
                        if (genreId != null) {
                            DesktopTonalPill(
                                text = genre.title,
                                onClick = { onEvent(DetailsState.Event.GenreSelected(genreId)) },
                                height = 34.dp,
                                modifier = Modifier.testTag("title_genre_${genre.id}"),
                            )
                        }
                    }
                }
            }
            if (details.otherTitles.isNotEmpty() || details.creators.isNotEmpty()) {
                DesktopTonalPill(
                    text = stringResource(
                        if (showMetadata) Res.string.community_collapse else Res.string.community_metadata,
                    ),
                    icon = DesktopIcons.Info,
                    onClick = { showMetadata = !showMetadata },
                    height = 34.dp,
                    modifier = Modifier.testTag("title_info"),
                )
                if (showMetadata) {
                    if (details.creators.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            details.creators.filter { it.title.isNotBlank() }.forEach { creator ->
                                val creatorId = creator.id
                                if (creatorId != null) {
                                    DesktopTonalPill(
                                        text = creator.title,
                                        onClick = { onEvent(DetailsState.Event.DirectorSelected(creatorId)) },
                                        height = 32.dp,
                                        modifier = Modifier.testTag("title_creator_${creator.id}"),
                                    )
                                } else {
                                    Text(creator.title, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (details.otherTitles.isNotEmpty()) {
                        Text(
                            text = details.otherTitles.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        DetailsSectionKind.SIMILAR -> {
            DesktopTonalPill(
                text = stringResource(Res.string.desktop_similar_title),
                icon = DesktopIcons.CatalogGrid,
                onClick = { onEvent(DetailsState.Event.SimilarSelected) },
                modifier = Modifier.testTag("title_similar"),
            )
        }

        DetailsSectionKind.UNIVERSE -> {
            if (details.viewingOrder.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DesktopSectionHeader(
                        title = stringResource(Res.string.desktop_viewing_order),
                        action = {
                            TextButton(
                                onClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                                modifier = Modifier.testTag("title_viewing_order"),
                            ) {
                                Text(
                                    text = stringResource(Res.string.desktop_viewing_order),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                    DesktopHorizontalCarousel {
                        items(details.viewingOrder, key = { "vo_${it.animeId}" }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = item.year?.toString().orEmpty(),
                                rating = item.rating,
                                type = item.type,
                                subtitle = item.relation,
                                onClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                                modifier = Modifier.width(cardSize.dp),
                            )
                        }
                    }
                }
            }
        }

        DetailsSectionKind.COMMENTS -> {
            val count = details.commentsCount.takeIf { it > 0 }?.let { " ($it)" }.orEmpty()
            DesktopTonalPill(
                text = stringResource(Res.string.community_comments) + count,
                icon = DesktopIcons.Chat,
                onClick = { onEvent(DetailsState.Event.CommentsSelected) },
                modifier = Modifier.testTag("title_comments"),
            )
        }

        DetailsSectionKind.REVIEWS -> {
            val count = details.reviewsCount.takeIf { it > 0 }?.let { " ($it)" }.orEmpty()
            DesktopTonalPill(
                text = stringResource(Res.string.community_reviews) + count,
                icon = DesktopIcons.Star,
                onClick = { onEvent(DetailsState.Event.ReviewsSelected) },
                modifier = Modifier.testTag("title_reviews"),
            )
        }

        DetailsSectionKind.RATING -> {
            DesktopTonalPill(
                text = stringResource(DetailsRes.string.details_rating_button),
                icon = DesktopIcons.Star,
                onClick = { onEvent(DetailsState.Event.RatingScreenSelected) },
                modifier = Modifier.testTag("title_rating"),
            )
        }

        DetailsSectionKind.COLLECTIONS -> {
            DesktopTonalPill(
                text = stringResource(DetailsRes.string.details_collections_button),
                icon = DesktopIcons.Collections,
                onClick = { onEvent(DetailsState.Event.CollectionsSelected) },
                modifier = Modifier.testTag("title_collections"),
            )
        }

        else -> Unit
    }
}
