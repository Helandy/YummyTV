package su.afk.yummy.tv.feature.reviews.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.reviews.model.ReviewSort
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_new
import su.afk.yummy.tv.feature.reviews.resources.reviews_old
import su.afk.yummy.tv.feature.reviews.resources.reviews_top

/** Подпись сортировки рецензий. */
fun ReviewSort.labelRes(): StringResource = when (this) {
    ReviewSort.NEW -> Res.string.reviews_new
    ReviewSort.OLD -> Res.string.reviews_old
    ReviewSort.TOP -> Res.string.reviews_top
}
