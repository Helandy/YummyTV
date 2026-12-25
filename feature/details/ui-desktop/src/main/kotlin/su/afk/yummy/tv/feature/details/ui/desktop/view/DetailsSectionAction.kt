package su.afk.yummy.tv.feature.details.ui.desktop.view

import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_viewing_order
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.core.designsystem.desktop.community_collapse
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.designsystem.desktop.community_creators
import su.afk.yummy.tv.core.designsystem.desktop.community_metadata
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.library_add
import su.afk.yummy.tv.core.designsystem.desktop.library_favorite
import su.afk.yummy.tv.core.designsystem.desktop.library_remove
import su.afk.yummy.tv.core.designsystem.desktop.library_unfavorite
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_collections_button
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.ui.desktop.utils.labelRes
import su.afk.yummy.tv.feature.details.details.DetailsState

@Composable
internal fun DetailsSectionAction(section: DetailsSectionKind, details: AnimeDetails, onEvent: (DetailsState.Event) -> Unit) {
    var showMetadata by remember(details.id) { mutableStateOf(false) }
    when (section) {
        DetailsSectionKind.INFO -> Column {
            details.studios.filter { it.title.isNotBlank() }.forEach { studio ->
                val studioId = studio.id
                if (studioId != null) TextButton(
                    onClick = { onEvent(DetailsState.Event.StudioSelected(studioId, studio.url)) },
                    modifier = Modifier.testTag("title_studio_${studio.id}"),
                ) { Text(studio.title) } else Text(studio.title, style = MaterialTheme.typography.bodySmall)
            }
            details.genres.filter { it.title.isNotBlank() }.forEach { genre ->
                val genreId = genre.id
                if (genreId != null) TextButton(
                    onClick = { onEvent(DetailsState.Event.GenreSelected(genreId)) },
                    modifier = Modifier.testTag("title_genre_${genre.id}"),
                ) { Text(genre.title) } else Text(genre.title, style = MaterialTheme.typography.bodySmall)
            }
            if (details.otherTitles.isNotEmpty() || details.creators.isNotEmpty()) {
                TextButton(
                    onClick = { showMetadata = !showMetadata },
                    modifier = Modifier.testTag("title_info"),
                ) {
                    Text(
                        stringResource(
                            if (showMetadata) Res.string.community_collapse else Res.string.community_metadata,
                        ),
                    )
                }
                if (showMetadata) {
                    if (details.creators.isNotEmpty()) {
                        details.creators.filter { it.title.isNotBlank() }.forEach { creator ->
                            val creatorId = creator.id
                            if (creatorId != null) TextButton(
                                onClick = { onEvent(DetailsState.Event.DirectorSelected(creatorId)) },
                                modifier = Modifier.testTag("title_creator_${creator.id}"),
                            ) { Text(creator.title) } else Text(creator.title, style = MaterialTheme.typography.bodySmall)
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
        DetailsSectionKind.SIMILAR ->  {
            OutlinedButton(
                onClick = { onEvent(DetailsState.Event.SimilarSelected) },
                modifier = Modifier.testTag("title_similar"),
            ) { Text(stringResource(Res.string.desktop_similar_title)) }
        }
        DetailsSectionKind.UNIVERSE ->  {
            if (details?.viewingOrder?.isNotEmpty() == true) {
                OutlinedButton(
                    onClick = { onEvent(DetailsState.Event.ViewingOrderSelected) },
                    modifier = Modifier.testTag("title_viewing_order"),
                ) { Text(stringResource(Res.string.desktop_viewing_order)) }
            }
        }
        DetailsSectionKind.COMMENTS ->  {
            OutlinedButton(
                onClick = { onEvent(DetailsState.Event.CommentsSelected) },
                modifier = Modifier.testTag("title_comments"),
            ) {
                val count = details?.commentsCount?.takeIf { it > 0 }?.let { " ($it)" }.orEmpty()
                Text(stringResource(Res.string.community_comments) + count)
            }
        }
        DetailsSectionKind.REVIEWS ->  {
            OutlinedButton(
                onClick = { onEvent(DetailsState.Event.ReviewsSelected) },
                modifier = Modifier.testTag("title_reviews"),
            ) {
                val count = details?.reviewsCount?.takeIf { it > 0 }?.let { " ($it)" }.orEmpty()
                Text(stringResource(Res.string.community_reviews) + count)
            }
        }
        DetailsSectionKind.RATING ->  {
            OutlinedButton(onClick = { onEvent(DetailsState.Event.RatingScreenSelected) }, modifier = Modifier.testTag("title_rating")) {
                Text(stringResource(DetailsRes.string.details_rating_button))
            }
        }
        DetailsSectionKind.COLLECTIONS ->  {
            OutlinedButton(onClick = { onEvent(DetailsState.Event.CollectionsSelected) }, modifier = Modifier.testTag("title_collections")) {
                Text(stringResource(DetailsRes.string.details_collections_button))
            }
        }
        else -> Unit
    }
}
