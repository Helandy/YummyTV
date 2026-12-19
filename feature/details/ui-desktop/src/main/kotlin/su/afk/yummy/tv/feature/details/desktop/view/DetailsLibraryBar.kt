package su.afk.yummy.tv.feature.details.desktop.view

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
import su.afk.yummy.tv.feature.details.desktop.utils.labelRes
import su.afk.yummy.tv.feature.details.details.DetailsState

@Composable
internal fun DetailsLibraryBar(
    details: AnimeDetails?,
    state: DetailsState.State,
    onEvent: (DetailsState.Event) -> Unit,
) {
    var listMenuExpanded by remember(details?.id) { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.isSignedIn) {
                    Box {
                        OutlinedButton(
                            onClick = { listMenuExpanded = true },
                            modifier = Modifier.testTag("libraryList"),
                        ) {
                            Text(stringResource(state.libraryList?.labelRes() ?: Res.string.library_add))
                        }
                        DropdownMenu(
                            expanded = listMenuExpanded,
                            onDismissRequest = { listMenuExpanded = false },
                        ) {
                            UserAnimeList.entries.forEach { list ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(list.labelRes())) },
                                    onClick = {
                                        listMenuExpanded = false
                                        onEvent(DetailsState.Event.LibraryListSelected(list))
                                    },
                                    modifier = Modifier.testTag("librarySet_${list.id}"),
                                )
                            }
                            if (state.isInLibrary) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.library_remove)) },
                                    onClick = {
                                        listMenuExpanded = false
                                        onEvent(DetailsState.Event.LibraryToggled)
                                    },
                                    modifier = Modifier.testTag("libraryRemove"),
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onEvent(DetailsState.Event.FavoriteToggled) },
                        modifier = Modifier.testTag("libraryFavorite"),
                    ) {
                        Text(
                            stringResource(
                                if (state.isFavorite) Res.string.library_unfavorite else Res.string.library_favorite,
                            ),
                        )
                    }
                }

                if (state.isSignedIn) {
                    OutlinedButton(
                        onClick = { onEvent(DetailsState.Event.SubscriptionsRouteSelected) },
                        modifier = Modifier.testTag("title_subscriptions"),
                    ) { Text(stringResource(Res.string.desktop_subscriptions_title)) }
                }
                OutlinedButton(
                    onClick = { onEvent(DetailsState.Event.BloggerVideosSelected) },
                    modifier = Modifier.testTag("title_blogger_videos"),
                ) { Text(stringResource(Res.string.desktop_blogger_videos)) }
            }

            if (details != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { onEvent(DetailsState.Event.FullDetailsSelected) }, modifier = Modifier.testTag("title_full_details")) {
                        Text(stringResource(DetailsRes.string.details_full_details))
                    }
                    OutlinedButton(onClick = { onEvent(DetailsState.Event.EpisodesSelected) }, modifier = Modifier.testTag("title_episodes")) {
                        Text(stringResource(Res.string.desktop_episodes))
                    }
                    OutlinedButton(onClick = { onEvent(DetailsState.Event.TrailersSelected) }, modifier = Modifier.testTag("title_trailers")) {
                        Text(stringResource(DetailsRes.string.details_trailers))
                    }
                }
            }
        }
    }
}
