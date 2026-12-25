package su.afk.yummy.tv.feature.collection.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_sort_best
import su.afk.yummy.tv.feature.collection.resources.collection_sort_new
import su.afk.yummy.tv.feature.collection.resources.collection_sort_old

/** Подпись сортировки каталога коллекций. */
fun CollectionSort.labelRes(): StringResource = when (this) {
    CollectionSort.NEW -> Res.string.collection_sort_new
    CollectionSort.BEST -> Res.string.collection_sort_best
    CollectionSort.OLD -> Res.string.collection_sort_old
}
