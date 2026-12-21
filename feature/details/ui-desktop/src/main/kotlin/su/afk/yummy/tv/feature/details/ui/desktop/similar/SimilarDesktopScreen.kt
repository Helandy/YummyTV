package su.afk.yummy.tv.feature.details.ui.desktop.similar

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_ai
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_dislike
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_dismiss
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_hide
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_like
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_restore
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_users
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.details.details.model.SimilarUiState
import su.afk.yummy.tv.feature.details.similar.SimilarState

@Composable
fun SimilarDesktopScreen(state: SimilarState.State, effect: Flow<SimilarState.Effect>, onEvent: (SimilarState.Event) -> Unit) {
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is SimilarState.Effect.ShowToast -> notice = action.message.effectText()
            }
        }
    }
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onEvent(SimilarState.Event.BackSelected) }, modifier = Modifier.testTag("similarBack")) {
                Text(stringResource(Res.string.desktop_back))
            }
            Text(stringResource(Res.string.desktop_similar_title), style = MaterialTheme.typography.headlineSmall)
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onEvent(SimilarState.Event.SourceSelected(false)) }, enabled = state.fromAi, modifier = Modifier.testTag("similarUsers")) {
                    Text(stringResource(Res.string.desktop_similar_users))
                }
                OutlinedButton(onClick = { onEvent(SimilarState.Event.SourceSelected(true)) }, enabled = !state.fromAi, modifier = Modifier.testTag("similarAi")) {
                    Text(stringResource(Res.string.desktop_similar_ai))
                }
                OutlinedButton(
                    onClick = { onEvent(SimilarState.Event.RecommendationVisibilityToggled) },
                    enabled = !state.isRecommendationMutationPending,
                    modifier = Modifier.testTag("similarVisibility"),
                ) {
                    Text(stringResource(if (state.isRecommendationIgnored) Res.string.desktop_similar_restore else Res.string.desktop_similar_hide))
                }
            }
            notice?.let { message ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { notice = null }) { Text(stringResource(Res.string.desktop_similar_dismiss)) }
                }
            }
            when (val content = state.similarState) {
                SimilarUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                SimilarUiState.Empty -> Text(stringResource(Res.string.desktop_similar_empty))
                is SimilarUiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.desktop_error))
                    Button(onClick = { onEvent(SimilarState.Event.RetrySelected) }, modifier = Modifier.testTag("similarRetry")) {
                        Text(stringResource(Res.string.desktop_retry))
                    }
                }

                is SimilarUiState.Content -> LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("similarList"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(content.items, key = { it.animeId }) { item ->
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onEvent(SimilarState.Event.AnimeSelected(item.animeId)) }, modifier = Modifier.testTag("similarOpen_${item.animeId}")) {
                                    Text(item.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                }
                                val metadata = listOfNotNull(item.type?.takeIf { it.isNotBlank() }, item.year?.toString(), item.rating?.toString())
                                if (metadata.isNotEmpty()) Text(metadata.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                                if (!state.fromAi) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val enabled = item.animeId !in state.pendingVoteAnimeIds
                                        OutlinedButton(
                                            onClick = { onEvent(SimilarState.Event.VoteSelected(item.animeId, AnimeRecommendationVote.LIKE)) },
                                            enabled = enabled,
                                            modifier = Modifier.testTag("similarLike_${item.animeId}"),
                                        ) { Text("${if (item.vote == AnimeRecommendationVote.LIKE) "✓ " else ""}${stringResource(Res.string.desktop_similar_like)} (${item.likes})") }
                                        OutlinedButton(
                                            onClick = { onEvent(SimilarState.Event.VoteSelected(item.animeId, AnimeRecommendationVote.DISLIKE)) },
                                            enabled = enabled,
                                            modifier = Modifier.testTag("similarDislike_${item.animeId}"),
                                        ) { Text("${if (item.vote == AnimeRecommendationVote.DISLIKE) "✓ " else ""}${stringResource(Res.string.desktop_similar_dislike)} (${item.dislikes})") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
