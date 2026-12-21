package su.afk.yummy.tv.feature.bloggers.ui.mobile.details

import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_unsubscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_count
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_section
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileSectionLoading
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsState
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideoMobileCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloggerDetailsMobileScreen(
    state: BloggerDetailsState.State,
    effect: Flow<BloggerDetailsState.Effect>,
    onEvent: (BloggerDetailsState.Event) -> Unit,
) {
    val context = LocalContext.current
    val blogger = state.blogger
    val error = state.error?.asString()
    effect.collectAsEffect {
        if (it is BloggerDetailsState.Effect.ShowToast) {
            Toast.makeText(
                context,
                it.message,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    BackHandler { onEvent(BloggerDetailsState.Event.BackSelected) }
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = blogger?.nickname ?: stringResource(Res.string.blogger_details_title),
                onBack = { onEvent(BloggerDetailsState.Event.BackSelected) },
            )
        },
    ) {
        when {
            error != null -> MobileMessage(
                title = error.ifBlank { stringResource(Res.string.blogger_videos_error) },
                actionLabel = androidStringResource(CoreR.string.common_retry),
                onAction = { onEvent(BloggerDetailsState.Event.RetrySelected) },
            )

            state.loading -> MobileSectionLoading()

            blogger != null -> LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AsyncImage(
                            model = blogger.avatarUrl,
                            contentDescription = blogger.nickname,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape),
                        )
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(blogger.nickname, style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(Res.string.blogger_subscribers, blogger.subscribers))
                            Text(stringResource(Res.string.blogger_videos_count, blogger.videosCount))
                        }
                    }
                }
                item {
                    if (blogger.isSubscribed) {
                        OutlinedButton(
                            onClick = { onEvent(BloggerDetailsState.Event.SubscribeSelected) },
                            enabled = !state.subscribing,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(Res.string.blogger_unsubscribe)) }
                    } else {
                        Button(
                            onClick = { onEvent(BloggerDetailsState.Event.SubscribeSelected) },
                            enabled = !state.subscribing,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(Res.string.blogger_subscribe)) }
                    }
                }
                item {
                    Text(
                        stringResource(Res.string.blogger_videos_section),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (state.videos.isEmpty()) item { Text(stringResource(Res.string.blogger_videos_empty)) }
                items(state.videos, key = { lazyKey("bloggervideo", it.id) }) { video ->
                    BloggerVideoMobileCard(
                        video,
                        { onEvent(BloggerDetailsState.Event.VideoSelected(video.id)) },
                    )
                }
            }
        }
    }
}
