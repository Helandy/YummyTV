package su.afk.yummy.tv.feature.bloggers.ui.mobile.video

import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_about
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_comments
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_views
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileSectionLoading
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.PlatformBackHandler
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.utils.formatting.formatFeedDateTime
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideoCreatorCard
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideoHero
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideoReactions
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloggerVideoDetailsMobileScreen(
    state: BloggerVideoDetailsState.State,
    effect: Flow<BloggerVideoDetailsState.Effect>,
    onEvent: (BloggerVideoDetailsState.Event) -> Unit,
) {
    val openUrl = rememberPlatformOpenUrl()
    val showToast = rememberPlatformShowToast()
    val video = state.video
    val error = state.error?.asString()
    effect.collectAsEffect {
        when (it) {
            is BloggerVideoDetailsState.Effect.OpenVideo -> openUrl(it.url)
            is BloggerVideoDetailsState.Effect.ShowToast -> showToast(it.message)
        }
    }
    PlatformBackHandler { onEvent(BloggerVideoDetailsState.Event.BackSelected) }
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.blogger_video_details_title),
                onBack = { onEvent(BloggerVideoDetailsState.Event.BackSelected) },
            )
        },
    ) {
        when {
            error != null -> MobileMessage(
                title = error.ifBlank { stringResource(Res.string.blogger_videos_error) },
                actionLabel = stringResource(DesignSystemRes.string.common_retry),
                onAction = { onEvent(BloggerVideoDetailsState.Event.RetrySelected) },
            )

            state.loading -> MobileSectionLoading()

            video != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BloggerVideoHero(
                    video = video,
                    onWatch = { onEvent(BloggerVideoDetailsState.Event.WatchSelected) },
                )
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(
                            Res.string.blogger_video_views,
                            video.views.toCompactCount(),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "• ${video.publishedAt.formatFeedDateTime()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BloggerVideoCreatorCard(
                    creator = video.creator,
                    onClick = { onEvent(BloggerVideoDetailsState.Event.BloggerSelected) },
                )
                BloggerVideoReactions(
                    reaction = video.reaction,
                    enabled = true,
                    onVote = { onEvent(BloggerVideoDetailsState.Event.VoteSelected(it)) },
                )
                FilledTonalButton(
                    onClick = { onEvent(BloggerVideoDetailsState.Event.CommentsSelected) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null)
                    Text(
                        text = stringResource(
                            Res.string.blogger_video_comments,
                            video.commentsCount.toCompactCount(),
                        ),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (video.description.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.blogger_video_about),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = video.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
