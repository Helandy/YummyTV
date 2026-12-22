package su.afk.yummy.tv.data.catalog.network

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.parameter

/** Общие параметры каталога. У случайной выдачи нет направления сортировки. */
internal fun HttpRequestBuilder.catalogRequest(
    limit: Int,
    offset: Int,
    query: String = "",
    sort: String? = null,
    forward: Boolean? = null,
) {
    if (query.isNotBlank()) parameter("q", query)
    if (sort != null) {
        parameter("sort", sort)
        if (sort != "random" && forward != null) parameter("sort_forward", forward)
    }
    parameter("limit", limit)
    parameter("offset", offset)
}
