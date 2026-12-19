package su.afk.yummy.tv.feature.details.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_collections_button
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_metadata
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_year
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_type
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_status
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_age
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_views
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_rating
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_titles
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_relations_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_creators
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_studios
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_rating_votes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_your_rating
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_not_rated
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_views
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_browser
import su.afk.yummy.tv.feature.details.resources.details_episodes

@Composable
fun DetailsAuxiliaryDesktopScreen(
    kind: DetailsAuxiliaryKind,
    state: DetailsState.State,
    episode: String? = null,
    onEvent: (DetailsState.Event) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val titleRes = when (kind) {
        DetailsAuxiliaryKind.FULL -> Res.string.details_full_details
        DetailsAuxiliaryKind.TRAILERS -> Res.string.details_trailers
        DetailsAuxiliaryKind.RATING -> Res.string.details_rating_button
        DetailsAuxiliaryKind.COLLECTIONS -> Res.string.details_collections_button
        DetailsAuxiliaryKind.EPISODE_DUBBINGS -> Res.string.details_episodes
    }
    val title = stringResource(titleRes)
    val details = state.details
    val isLoading = state.isLoading && details == null
    val error = state.error != null && details == null

    BaseDesktopScreen(
        isLoading = isLoading,
        isEmpty = false,
        error = if (error) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(DetailsState.Event.RetrySelected) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(DetailsState.Event.BackSelected) }, modifier = Modifier.testTag("detailsAuxBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    details?.title?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        },
    ) {
        when (kind) {
            DetailsAuxiliaryKind.FULL -> {
                    details?.let { anime ->
                        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (anime.description.isNotBlank()) {
                                item {
                                    Text(stringResource(DesktopRes.string.desktop_full_description), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(anime.description, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                            item {
                                Text(stringResource(DesktopRes.string.desktop_full_metadata), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    anime.year?.let { Text("${stringResource(DesktopRes.string.desktop_full_year)}: $it") }
                                    anime.type?.takeIf { it.isNotBlank() }?.let { Text("${stringResource(DesktopRes.string.desktop_full_type)}: $it") }
                                    anime.status?.takeIf { it.isNotBlank() }?.let { Text("${stringResource(DesktopRes.string.desktop_full_status)}: $it") }
                                    anime.ageRating?.takeIf { it.isNotBlank() }?.let { Text("${stringResource(DesktopRes.string.desktop_full_age)}: $it") }
                                    anime.views?.let { Text("${stringResource(DesktopRes.string.desktop_full_views)}: $it") }
                                    anime.episodes?.count?.let { Text("${stringResource(DesktopRes.string.desktop_full_episodes)}: $it") }
                                    anime.rating.average?.let { Text("${stringResource(DesktopRes.string.desktop_full_rating)}: %.1f / 10".format(it)) }
                                }
                            }
                            anime.otherTitles.takeIf { it.isNotEmpty() }?.let { titles ->
                                item {
                                    Text(stringResource(DesktopRes.string.desktop_full_titles), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(titles.joinToString(" · "))
                                }
                            }
                            anime.genres.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { genres ->
                                item {
                                    Text(stringResource(DesktopRes.string.desktop_full_relations_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        genres.forEach { genre ->
                                            TextButton(onClick = { onEvent(DetailsState.Event.GenreSelected(checkNotNull(genre.id))) }) { Text(genre.title) }
                                        }
                                    }
                                }
                            }
                            anime.creators.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { creators ->
                                item {
                                    Text(stringResource(DesktopRes.string.desktop_full_creators), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        creators.forEach { creator ->
                                            TextButton(onClick = { onEvent(DetailsState.Event.DirectorSelected(checkNotNull(creator.id))) }) { Text(creator.title) }
                                        }
                                    }
                                }
                            }
                            anime.studios.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { studios ->
                                item {
                                    Text(stringResource(DesktopRes.string.desktop_full_studios), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        studios.forEach { studio ->
                                            TextButton(onClick = { onEvent(DetailsState.Event.StudioSelected(checkNotNull(studio.id), studio.url)) }) { Text(studio.title) }
                                        }
                                    }
                                }
                            }
                        }
                    }
            }

            DetailsAuxiliaryKind.TRAILERS -> {
                when {
                    state.isExtrasLoading && state.trailers.isEmpty() -> BoxCenter { CircularProgressIndicator() }
                    state.trailers.isEmpty() -> Text(stringResource(DesktopRes.string.desktop_empty), modifier = Modifier.padding(20.dp))
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.trailers) { trailer ->
                            TrailerRow(trailer) { url -> runCatching { uriHandler.openUri(url) } }
                        }
                    }
                }
            }

            DetailsAuxiliaryKind.RATING -> {
                val overview = state.ratingOverview
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(overview?.average?.let { "%.2f / 10".format(it) } ?: stringResource(DesktopRes.string.desktop_empty), style = MaterialTheme.typography.headlineMedium)
                    Text("${overview?.votes ?: 0} ${stringResource(DesktopRes.string.desktop_aux_rating_votes)} · ${state.userRating?.let { "${stringResource(DesktopRes.string.desktop_aux_your_rating)}: $it" } ?: stringResource(DesktopRes.string.desktop_aux_not_rated)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    overview?.distribution?.forEachIndexed { index, count ->
                        Text("${index + 1}: $count")
                    }
                }
            }

            DetailsAuxiliaryKind.COLLECTIONS -> {
                if (state.collections.isEmpty()) {
                    Text(stringResource(DesktopRes.string.desktop_empty), modifier = Modifier.padding(20.dp))
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.collections) { collection ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onEvent(DetailsState.Event.CollectionSelected(collection.id)) }
                                .testTag("collection_${collection.id}").padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(collection.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            collection.description.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            collection.views?.let { Text("${stringResource(DesktopRes.string.desktop_aux_views)}: $it", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }

            DetailsAuxiliaryKind.EPISODE_DUBBINGS -> {
                val videos = (state.videosState as? VideosUiState.Content)?.videos.orEmpty()
                    .filter { episode == null || it.episode == episode }
                if (videos.isEmpty()) {
                    Text(stringResource(DesktopRes.string.desktop_empty), modifier = Modifier.padding(20.dp))
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(videos) { video ->
                        Text("${stringResource(DesktopRes.string.desktop_aux_episode)} ${video.episode} · ${video.dubbing} · ${video.player}", modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailerRow(trailer: AnimeTrailer, open: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(trailer.youtubeVideoId?.let { "YouTube · $it" } ?: trailer.iframeUrl, maxLines = 2)
            Text(trailer.externalWatchUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        OutlinedButton(onClick = { open(trailer.externalWatchUrl) }, modifier = Modifier.testTag("openTrailer")) {
            Text(stringResource(DesktopRes.string.desktop_browser))
        }
    }
}

@Composable
private fun BoxCenter(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
