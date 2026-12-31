package su.afk.yummy.tv.feature.details.ui.desktop.full

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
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
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullDetailsDesktopScreen(
    state: FullDetailsState.State,
    effect: Flow<FullDetailsState.Effect>,
    onEvent: (FullDetailsState.Event) -> Unit,
) {
    val details = state.details
    val listState = rememberLazyListState()
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = false,
        error = if (state.error != null) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(FullDetailsState.Event.RetrySelected) },
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(DesktopRes.string.desktop_back),
                    onClick = { onEvent(FullDetailsState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("detailsAuxBack"),
                )
                Column {
                    Text(
                        text = stringResource(Res.string.details_full_details),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    details?.title?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) {
        details?.let { anime ->
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 880.dp).fillMaxSize().padding(end = 12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (anime.description.isNotBlank()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DesktopSectionHeader(
                                        title = stringResource(DesktopRes.string.desktop_full_description),
                                    )
                                    Text(
                                        text = anime.description,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DesktopSectionHeader(title = stringResource(DesktopRes.string.desktop_full_metadata))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    anime.year?.let {
                                        MetaRow(stringResource(DesktopRes.string.desktop_full_year), it.toString())
                                    }
                                    anime.type?.takeIf {
                                        it.isNotBlank()
                                    }?.let { MetaRow(stringResource(DesktopRes.string.desktop_full_type), it) }
                                    anime.status?.takeIf {
                                        it.isNotBlank()
                                    }?.let { MetaRow(stringResource(DesktopRes.string.desktop_full_status), it) }
                                    anime.ageRating?.takeIf {
                                        it.isNotBlank()
                                    }?.let { MetaRow(stringResource(DesktopRes.string.desktop_full_age), it) }
                                    anime.views?.let {
                                        MetaRow(stringResource(DesktopRes.string.desktop_full_views), it.toString())
                                    }
                                    anime.episodes?.count?.let {
                                        MetaRow(stringResource(DesktopRes.string.desktop_full_episodes), it.toString())
                                    }
                                    anime.rating.average?.let {
                                        MetaRow(
                                            stringResource(DesktopRes.string.desktop_full_rating),
                                            "%.1f / 10".format(it),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    anime.otherTitles.takeIf { it.isNotEmpty() }?.let { titles ->
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DesktopSectionHeader(title = stringResource(DesktopRes.string.desktop_full_titles))
                                    Text(
                                        text = titles.joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    anime.genres.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { genres ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(DesktopRes.string.desktop_full_relations_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    genres.forEach { genre ->
                                        DesktopTonalPill(
                                            text = genre.title,
                                            onClick = {
                                                onEvent(FullDetailsState.Event.GenreSelected(checkNotNull(genre.id)))
                                            },
                                            height = 36.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    anime.creators.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { creators ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DesktopSectionHeader(title = stringResource(DesktopRes.string.desktop_full_creators))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    creators.forEach { creator ->
                                        DesktopTonalPill(
                                            text = creator.title,
                                            onClick = {
                                                onEvent(
                                                    FullDetailsState.Event.DirectorSelected(checkNotNull(creator.id)),
                                                )
                                            },
                                            height = 36.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    anime.studios.filter { it.id != null }.takeIf { it.isNotEmpty() }?.let { studios ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DesktopSectionHeader(title = stringResource(DesktopRes.string.desktop_full_studios))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    studios.forEach { studio ->
                                        DesktopTonalPill(
                                            text = studio.title,
                                            onClick = {
                                                onEvent(
                                                    FullDetailsState.Event.StudioSelected(
                                                        checkNotNull(studio.id),
                                                        studio.url,
                                                    ),
                                                )
                                            },
                                            height = 36.dp,
                                        )
                                    }
                                }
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
}

@Composable
private fun MetaRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
