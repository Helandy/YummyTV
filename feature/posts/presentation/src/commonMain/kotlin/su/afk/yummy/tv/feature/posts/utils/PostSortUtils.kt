package su.afk.yummy.tv.feature.posts.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.posts.model.PostSort
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_best
import su.afk.yummy.tv.feature.posts.resources.posts_new
import su.afk.yummy.tv.feature.posts.resources.posts_old

/** Подпись сортировки постов. */
fun PostSort.labelRes(): StringResource = when (this) {
    PostSort.NEW -> Res.string.posts_new
    PostSort.OLD -> Res.string.posts_old
    PostSort.BEST -> Res.string.posts_best
}
