package su.afk.yummy.tv.feature.bloggers.ui.desktop.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoVote
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_open_page
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_about
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_comments
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_dislike
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_like
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_load_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_reactions_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_spoiler
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_views
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_watch
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun BloggerVideoDetailsDesktopScreen(
    state: su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.State,
    effect: Flow<su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect>,
    onEvent: (su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect, uriHandler) {
        effect.collect { event ->
            when (event) {
                is su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect.OpenVideo -> runCatching {
                    uriHandler.openUri(event.url)
                }
                is su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect.ShowToast ->
                    notice =
                        event.message
            }
        }
    }
    val video = state.video
    BaseDesktopScreen(
        isLoading = state.loading && video == null,
        isEmpty = !state.loading && video == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.blogger_video_load_error) else null,
        onRetry = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.blogger_videos_empty)) },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.BackSelected)
                    }, modifier = Modifier.testTag("bloggerVideoBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(
                        stringResource(Res.string.blogger_video_details_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        video?.let { data ->
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    data.previewUrl?.let {
                        AsyncImage(
                            model = it,
                            contentDescription = data.title,
                            modifier = Modifier.fillMaxWidth().size(400.dp).clickable {
                                onEvent(
                                    su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.WatchSelected,
                                )
                            },
                        )
                    }
                    Text(data.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${data.creator.nickname} · ${data.category.title}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(Res.string.blogger_video_views, data.views.toString()),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (data.hasSpoiler) {
                        Text(
                            stringResource(Res.string.blogger_video_spoiler),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = {
                        onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.WatchSelected)
                    }, modifier = Modifier.testTag("watchBloggerVideo")) {
                        Text(stringResource(Res.string.blogger_video_watch))
                    }
                    OutlinedButton(onClick = {
                        onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.BloggerSelected)
                    }, modifier = Modifier.testTag("openBlogger")) {
                        Text(stringResource(Res.string.blogger_open_page))
                    }
                }
                item {
                    Text(
                        stringResource(Res.string.blogger_video_about),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(data.description)
                }
                item {
                    Text(
                        stringResource(Res.string.blogger_video_reactions_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            onEvent(
                                su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.VoteSelected(
                                    BloggerVideoVote.LIKE,
                                ),
                            )
                        }, enabled = !state.voting, modifier = Modifier.testTag("bloggerVideoLike")) {
                            Text("${stringResource(Res.string.blogger_video_like)} · ${data.reaction.likes}")
                        }
                        OutlinedButton(onClick = {
                            onEvent(
                                su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.VoteSelected(
                                    BloggerVideoVote.DISLIKE,
                                ),
                            )
                        }, enabled = !state.voting, modifier = Modifier.testTag("bloggerVideoDislike")) {
                            Text("${stringResource(Res.string.blogger_video_dislike)} · ${data.reaction.dislikes}")
                        }
                    }
                }
                item {
                    Button(onClick = {
                        onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.CommentsSelected)
                    }, modifier = Modifier.testTag("bloggerVideoComments")) {
                        Text(stringResource(Res.string.blogger_video_comments, data.commentsCount.toString()))
                    }
                }
            }
        }
    }
}
