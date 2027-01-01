package su.afk.yummy.tv.core.model.anime.utils

import su.afk.yummy.tv.core.model.anime.AnimeDetails

/** Ссылка на страницу тайтла на Кинопоиске по `remote_ids.kp_id`. */
fun AnimeDetails.kinopoiskUrl(): String? = kinopoiskUrl(kinopoiskId)

/** Ссылка на страницу тайтла на Shikimori по `remote_ids.shikimori_id`. */
fun AnimeDetails.shikimoriUrl(): String? = shikimoriUrl(shikimoriId)

/** Ссылка на страницу тайтла на MyAnimeList по `remote_ids.myanimelist_id`. */
fun AnimeDetails.myAnimeListUrl(): String? = myAnimeListUrl(malId)

fun kinopoiskUrl(kinopoiskId: Int?): String? =
    kinopoiskId?.takeIf { it > 0 }?.let { "https://www.kinopoisk.ru/film/$it/" }

fun shikimoriUrl(shikimoriId: Int?): String? =
    shikimoriId?.takeIf { it > 0 }?.let { "https://shikimori.io/animes/$it" }

fun myAnimeListUrl(malId: Int?): String? =
    malId?.takeIf { it > 0 }?.let { "https://myanimelist.net/anime/$it" }
