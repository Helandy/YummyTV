package su.afk.yummy.tv.core.network.yani

import io.ktor.http.Url

/** Хост встроенного [YANI_BASE_URL]: выводится из него, отдельно не задаётся. */
internal val YANI_API_HOST: String = Url(YANI_BASE_URL).host
