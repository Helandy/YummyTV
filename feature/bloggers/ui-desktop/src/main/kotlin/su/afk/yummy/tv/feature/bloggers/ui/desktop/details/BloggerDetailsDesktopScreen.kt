package su.afk.yummy.tv.feature.bloggers.ui.desktop.details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_details_load_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_unsubscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_count
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_section
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun BloggerDetailsDesktopScreen(
    state: BloggerDetailsState.State,
    effect: Flow<BloggerDetailsState.Effect>,
    onEvent: (BloggerDetailsState.Event) -> Unit,
) {
    val blogger = state.blogger
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { if (it is BloggerDetailsState.Effect.ShowToast) notice = it.message }
    }
    BaseDesktopScreen(
        isLoading = state.loading && blogger == null,
        isEmpty = !state.loading && blogger == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.blogger_details_load_error) else null,
        onRetry = { onEvent(BloggerDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.blogger_videos_empty)) },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = {
                        onEvent(BloggerDetailsState.Event.BackSelected)
                    }, modifier = Modifier.testTag("bloggerDetailsBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(
                        blogger?.nickname ?: stringResource(Res.string.blogger_details_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        blogger?.let { data ->
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(Res.string.blogger_subscribers, data.subscribers),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(Res.string.blogger_videos_count, data.videosCount),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = {
                    onEvent(BloggerDetailsState.Event.SubscribeSelected)
                }, enabled = !state.subscribing, modifier = Modifier.testTag("bloggerSubscribe")) {
                    Text(
                        stringResource(
                            if (data.isSubscribed) Res.string.blogger_unsubscribe else Res.string.blogger_subscribe,
                        ),
                    )
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            stringResource(Res.string.blogger_videos_section),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    items(state.videos, key = { it.id }) { video ->
                        Column(
                            Modifier.fillMaxWidth().clickable {
                                onEvent(BloggerDetailsState.Event.VideoSelected(video.id))
                            }.testTag("bloggerDetailsVideo_${video.id}").padding(12.dp),
                        ) {
                            Text(video.title, style = MaterialTheme.typography.titleMedium)
                            Text(video.description, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
