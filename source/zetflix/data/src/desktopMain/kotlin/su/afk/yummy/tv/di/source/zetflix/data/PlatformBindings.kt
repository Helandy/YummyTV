package su.afk.yummy.tv.di.source.zetflix.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixWebBrowser
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixMessages
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams

internal actual fun Module.platformBindings() {
    factory<ZetflixWebBrowser> {
        object : ZetflixWebBrowser {
            override suspend fun resolveMirror(catalogUrl: String): String? = null
            override suspend fun load(
                url: String,
                movie: Boolean,
                parse: suspend (String) -> ZetflixStreams?,
            ): ZetflixStreams? = null
        }
    }
    factory<ZetflixMessages> {
        object : ZetflixMessages {
            override val notFound: String = "Видео не найдено на Zetflix"
        }
    }
}
