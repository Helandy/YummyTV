package su.afk.yummy.catalog.presentation.utils

// Yani отвечает HTTP 400 на запрос короче двух символов. Сохраняем фильтры без текста.
internal fun String.catalogQuery(): String = trim().takeIf { it.length >= 2 }.orEmpty()
