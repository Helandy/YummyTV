package su.afk.yummy.tv.feature.bloggers.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_new
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_old
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_top

/** Подпись сортировки видео блогеров. */
fun BloggerVideoSort.labelRes(): StringResource = when (this) {
    BloggerVideoSort.NEW -> Res.string.blogger_videos_sort_new
    BloggerVideoSort.TOP -> Res.string.blogger_videos_sort_top
    BloggerVideoSort.OLD -> Res.string.blogger_videos_sort_old
}
