package su.afk.yummy.tv.source.zetflix.data.network

import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams

internal interface ZetflixWebBrowser {
    suspend fun resolveMirror(catalogUrl: String): String?
    suspend fun load(
        url: String,
        movie: Boolean,
        parse: suspend (String) -> ZetflixStreams?,
    ): ZetflixStreams?
}
