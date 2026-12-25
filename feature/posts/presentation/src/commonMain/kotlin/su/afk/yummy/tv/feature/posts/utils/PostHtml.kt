package su.afk.yummy.tv.feature.posts.utils

import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.feature.posts.model.PostContentBlock

expect fun String.parsePostContent(excludedImageUrl: String? = null): List<PostContentBlock>

/** Все картинки поста в порядке показа: обложка, затем картинки из текста. */
fun PostDetails.imageUrls(): List<String> =
    buildList {
        previewImageUrl?.takeIf(String::isNotBlank)?.let(::add)
        contentHtml.parsePostContent(previewImageUrl)
            .filterIsInstance<PostContentBlock.Image>()
            .mapTo(this) { it.url }
    }.distinct()
