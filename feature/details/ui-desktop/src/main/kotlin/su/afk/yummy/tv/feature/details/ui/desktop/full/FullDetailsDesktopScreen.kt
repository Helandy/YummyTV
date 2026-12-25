package su.afk.yummy.tv.feature.details.ui.desktop.full

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_age
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_creators
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_metadata
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_rating
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_relations_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_status
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_studios
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_titles
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_type
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_views
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full_year
import su.afk.yummy.tv.feature.details.full.FullDetailsState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_full_details

@Composable
fun FullDetailsDesktopScreen(
    state: FullDetailsState.State,
    effect: Flow<FullDetailsState.Effect>,
    onEvent: (FullDetailsState.Event) -> Unit,
) {
    val details = state.details
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = false,
        error = if (state.error != null) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(FullDetailsState.Event.RetrySelected) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(FullDetailsState.Event.BackSelected) }, modifier = Modifier.testTag("detailsAuxBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Column {
                    Text(stringResource(Res.string.details_full_details), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    details?.title?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        },
    ) {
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
                                TextButton(onClick = { onEvent(FullDetailsState.Event.GenreSelected(checkNotNull(genre.id))) }) { Text(genre.title) }
                            }
                        }
                    }
                }
                anime.creators.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { creators ->
                    item {
                        Text(stringResource(DesktopRes.string.desktop_full_creators), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            creators.forEach { creator ->
                                TextButton(onClick = { onEvent(FullDetailsState.Event.DirectorSelected(checkNotNull(creator.id))) }) { Text(creator.title) }
                            }
                        }
                    }
                }
                anime.studios.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { studios ->
                    item {
                        Text(stringResource(DesktopRes.string.desktop_full_studios), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            studios.forEach { studio ->
                                TextButton(onClick = { onEvent(FullDetailsState.Event.StudioSelected(checkNotNull(studio.id), studio.url)) }) { Text(studio.title) }
                            }
                        }
                    }
                }
            }
        }
    }
}
