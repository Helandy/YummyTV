package su.afk.yummy.tv.feature.details.utils



private const val SITE_ORIGIN = "https://ru.yummyani.me"
internal const val CATALOG_ITEM_SEGMENT = "catalog"
internal const val CATALOG_ITEM_SUBSEGMENT = "item"

/** Хосты сайта yani, ссылки которых приложение умеет открывать (тот же список, что в манифесте). */
internal val SITE_HOSTS = setOf("yummyani.me", "ru.yummyani.me", "www.yummyani.me", "yani.tv", "www.yani.tv")

/** Страница тайтла на сайте: `https://ru.yummyani.me/catalog/item/{anime_url}`; без slug — null. */
fun animeSiteUrl(animeUrl: String): String? =
    animeUrl.trim().takeIf { it.isNotEmpty() }
        ?.let { "$SITE_ORIGIN/$CATALOG_ITEM_SEGMENT/$CATALOG_ITEM_SUBSEGMENT/$it" }
