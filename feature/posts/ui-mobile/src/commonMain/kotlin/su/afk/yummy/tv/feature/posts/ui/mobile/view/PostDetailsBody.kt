package su.afk.yummy.tv.feature.posts.ui.mobile.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.BlurredBackdropPoster
import su.afk.yummy.tv.core.designsystem.components.CachedAsyncImage
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.utils.formatting.formatRating
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.model.PostContentBlock
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_related_anime
import su.afk.yummy.tv.feature.posts.utils.parsePostContent

@Composable
internal fun PostDetailsBody(
    details: PostDetails,
    voting: Boolean,
    onEvent: (PostDetailsState.Event) -> Unit,
    onImageClick: (String) -> Unit,
) {
    val contentBlocks = remember(details.contentHtml, details.previewImageUrl) {
        details.contentHtml.parsePostContent(details.previewImageUrl)
    }
    LazyColumn(
        modifier = Modifier
            .mobileContentMaxWidth()
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PostDetailsHeader(
                details = details,
                onAuthorClick = {
                    onEvent(PostDetailsState.Event.AuthorSelected(details.author.id))
                },
            )
        }
        details.previewImageUrl?.takeIf(String::isNotBlank)?.let { url ->
            item {
                BlurredBackdropPoster(
                    url = url,
                    contentDescription = details.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onImageClick(url) },
                )
            }
        }
        items(contentBlocks, contentType = { block -> block::class }) { block ->
            when (block) {
                is PostContentBlock.Text -> Text(
                    block.value,
                    style = MaterialTheme.typography.bodyLarge,
                )

                is PostContentBlock.Image -> CachedAsyncImage(
                    block.url,
                    block.description,
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onImageClick(block.url) },
                    contentScale = ContentScale.FillWidth,
                )
            }
        }
        if (details.relatedAnime.isNotEmpty()) {
            item {
                Text(
                    stringResource(Res.string.posts_related_anime),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(details.relatedAnime, key = { lazyKey("postanime", it.id) }) { anime ->
                        ElevatedCard(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            onClick = { onEvent(PostDetailsState.Event.AnimeSelected(anime.id)) },
                            modifier = Modifier.width(150.dp),
                        ) {
                            anime.posterUrl?.let {
                                AsyncImage(
                                    it,
                                    anime.title,
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(.7f),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Column(
                                Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    anime.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                )
                                Text(
                                    listOfNotNull(
                                        anime.year?.toString(),
                                        anime.rating?.let { "★ ${it.formatRating()}" },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            PostEngagementPanel(
                reaction = details.reaction,
                comments = details.comments,
                voting = voting,
                onVote = { onEvent(PostDetailsState.Event.VoteSelected(it)) },
                onCommentsClick = { onEvent(PostDetailsState.Event.CommentsSelected) },
            )
        }
    }
}
