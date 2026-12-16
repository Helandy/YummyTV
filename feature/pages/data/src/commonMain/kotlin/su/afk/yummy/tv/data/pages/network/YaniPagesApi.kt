package su.afk.yummy.tv.data.pages.network

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider

class YaniPagesApi(
    private val clientProvider: YaniClientProvider,
) {
    suspend fun getPage(type: String): String =
        clientProvider.get().get("$YANI_BASE_URL/pages/$type").bodyAsText()
}
