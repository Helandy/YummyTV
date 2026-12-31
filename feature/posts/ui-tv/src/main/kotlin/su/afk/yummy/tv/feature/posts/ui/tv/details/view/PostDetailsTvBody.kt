package su.afk.yummy.tv.feature.posts.ui.tv.details.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.CachedAsyncImage
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.utils.formatting.formatFeedDateTime
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.domain.posts.model.PostVote
import su.afk.yummy.tv.domain.posts.model.RelatedPostAnime
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.model.PostContentBlock
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_comments
import su.afk.yummy.tv.feature.posts.resources.posts_related_anime
import su.afk.yummy.tv.feature.posts.resources.posts_views
import su.afk.yummy.tv.feature.posts.ui.tv.details.utils.compactCount
import su.afk.yummy.tv.feature.posts.ui.tv.view.PostVoteButton
import su.afk.yummy.tv.feature.posts.utils.parsePostContent

private val MinImageHeight = 180.dp
private val ImageFocusMargin = 24.dp

@Composable
internal fun PostDetailsTvBody(
    details: PostDetails,
    voting: Boolean,
    onEvent: (PostDetailsState.Event) -> Unit,
) {
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val likeFocusRequester = remember { FocusRequester() }
    val viewsLabel = stringResource(Res.string.posts_views, details.views.compactCount())
    val contentBlocks = remember(details.contentHtml, details.previewImageUrl) {
        details.contentHtml.parsePostContent(details.previewImageUrl)
    }
    // Картинка в фокусе должна помещаться на экран целиком: выше области списка её не
    // видно полностью, а FillWidth ещё и обрезал бы её по верху и низу.
    val density = LocalDensity.current
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val imageMaxHeight = if (viewportHeightPx > 0) {
        with(density) {
            (viewportHeightPx.toDp() - TvScreenPadding.Vertical * 2 - ImageFocusMargin * 2)
                .coerceAtLeast(MinImageHeight)
        }
    } else {
        Dp.Infinity
    }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height },
        state = listState,
        contentPadding = PaddingValues(
            start = TvScreenPadding.Horizontal,
            end = TvScreenPadding.Horizontal,
            top = TvScreenPadding.Vertical,
            bottom = TvScreenPadding.Vertical,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(
                details.category.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item {
            PostFocusableText(
                text = details.title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                verticalPadding = 10.dp,
                fillMaxWidth = true,
                coroutineScope = coroutineScope,
            )
        }
        // Профиль пользователя на ТВ не зарегистрирован, поэтому автор — не кнопка, а
        // обычная подпись; фокусируемость нужна для DPAD-скролла списка.
        item {
            PostFocusableText(
                text = "${details.author.nickname} · ${details.createdAt.formatFeedDateTime()}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                verticalPadding = 8.dp,
                fillMaxWidth = false,
                coroutineScope = coroutineScope,
            )
        }
        details.previewImageUrl?.takeIf(String::isNotBlank)?.let { url ->
            item {
                PostFocusableImage(
                    url = url,
                    description = details.title,
                    minHeight = Dp.Unspecified,
                    maxHeight = imageMaxHeight,
                    coroutineScope = coroutineScope,
                    onClick = { onEvent(PostDetailsState.Event.ImageSelected(url)) },
                )
            }
        }
        itemsIndexed(contentBlocks, key = { index, _ -> lazyKey("postblock", index) }) { _, block ->
            when (block) {
                is PostContentBlock.Text -> PostFocusableText(
                    text = block.value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    verticalPadding = 10.dp,
                    fillMaxWidth = true,
                    coroutineScope = null,
                )

                is PostContentBlock.Image -> PostFocusableImage(
                    url = block.url,
                    description = block.description,
                    minHeight = MinImageHeight,
                    maxHeight = imageMaxHeight,
                    coroutineScope = coroutineScope,
                    onClick = { onEvent(PostDetailsState.Event.ImageSelected(block.url)) },
                )
            }
        }
        if (details.relatedAnime.isNotEmpty()) {
            item {
                Text(
                    stringResource(Res.string.posts_related_anime),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item {
                PostDetailsRelatedAnimeRow(
                    relatedAnime = details.relatedAnime,
                    listState = listState,
                    coroutineScope = coroutineScope,
                    mainMenuFocusRequester = mainMenuFocusRequester,
                    likeFocusRequester = likeFocusRequester,
                    onAnimeSelected = { onEvent(PostDetailsState.Event.AnimeSelected(it)) },
                )
            }
        }
        item {
            Text(
                viewsLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PostVoteButton(
                    isLike = true,
                    count = details.reaction.likes,
                    selected = details.reaction.vote == PostVote.LIKE,
                    enabled = !voting,
                    modifier = Modifier.focusRequester(likeFocusRequester),
                    onClick = { if (!voting) onEvent(PostDetailsState.Event.VoteSelected(PostVote.LIKE)) },
                )
                PostVoteButton(
                    isLike = false,
                    count = details.reaction.dislikes,
                    selected = details.reaction.vote == PostVote.DISLIKE,
                    enabled = !voting,
                    onClick = { if (!voting) onEvent(PostDetailsState.Event.VoteSelected(PostVote.DISLIKE)) },
                )
                OutlinedButton(onClick = { onEvent(PostDetailsState.Event.CommentsSelected) }) {
                    Text(stringResource(Res.string.posts_comments, details.comments))
                }
            }
        }
    }
}

@Composable
private fun PostFocusableText(
    text: String,
    style: TextStyle,
    color: Color,
    verticalPadding: Dp,
    fillMaxWidth: Boolean,
    coroutineScope: CoroutineScope?,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val shape = RoundedCornerShape(12.dp)
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(shape)
            .background(if (focused) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
            .then(
                if (coroutineScope != null) {
                    Modifier
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .onFocusChanged {
                            if (it.isFocused) coroutineScope.launch { bringIntoViewRequester.bringIntoView() }
                        }
                } else {
                    Modifier
                },
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 16.dp, vertical = verticalPadding),
    )
}

@Composable
private fun PostFocusableImage(
    url: String,
    description: String?,
    minHeight: Dp,
    maxHeight: Dp,
    coroutineScope: CoroutineScope,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val shape = RoundedCornerShape(12.dp)
    CachedAsyncImage(
        url,
        description,
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(vertical = ImageFocusMargin)
            .heightIn(min = minHeight, max = maxHeight)
            .clip(shape)
            .then(if (focused) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .onFocusChanged {
                if (it.isFocused) coroutineScope.launch { bringIntoViewRequester.bringIntoView() }
            }
            .tvFocusableClick(
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
                focusedScale = 1f,
            ),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun PostDetailsRelatedAnimeRow(
    relatedAnime: List<RelatedPostAnime>,
    listState: LazyListState,
    coroutineScope: CoroutineScope,
    mainMenuFocusRequester: FocusRequester?,
    likeFocusRequester: FocusRequester,
    onAnimeSelected: (Int) -> Unit,
) {
    val relatedAnimeBringIntoViewRequester = remember { BringIntoViewRequester() }
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(relatedAnimeBringIntoViewRequester),
        contentPadding = PaddingValues(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(relatedAnime, key = { index, anime -> lazyKey("postanime", anime.id, index) }) { index, anime ->
            val cardShape = RoundedCornerShape(12.dp)
            Card(
                modifier = Modifier
                    .width(190.dp)
                    .onFocusChanged {
                        if (it.isFocused) {
                            coroutineScope.launch { relatedAnimeBringIntoViewRequester.bringIntoView() }
                        }
                    }
                    .focusProperties {
                        // крайняя левая карточка уводит фокус в боковое меню,
                        // крайняя правая не даёт фокусу «уехать» в пустоту
                        if (index == 0) mainMenuFocusRequester?.let { left = it }
                        if (index == relatedAnime.lastIndex) right = FocusRequester.Cancel
                    }
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                            coroutineScope.launch {
                                val lastItemIndex = listState.layoutInfo.totalItemsCount - 1
                                if (lastItemIndex >= 0) listState.scrollToItem(lastItemIndex)
                                requestFocusUntilTimeout(likeFocusRequester)
                            }
                            true
                        } else {
                            false
                        }
                    }
                    .tvFocusableClick(onClick = { onAnimeSelected(anime.id) }, shape = cardShape),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                anime.posterUrl?.let {
                    CachedAsyncImage(
                        it,
                        anime.title,
                        Modifier.fillMaxWidth().aspectRatio(.7f),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(anime.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    Text(
                        listOfNotNull(
                            anime.year?.toString(),
                            anime.rating?.let { "★ %.1f".format(it) },
                        ).joinToString(" · "),
                    )
                }
            }
        }
    }
}
