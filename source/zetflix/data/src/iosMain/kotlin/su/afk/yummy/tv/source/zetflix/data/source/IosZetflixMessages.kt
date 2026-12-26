package su.afk.yummy.tv.source.zetflix.data.source

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal class IosZetflixMessages : ZetflixMessages {
    override val notFound: String
        get() {
            val lang = (NSLocale.preferredLanguages.firstOrNull() as? String)?.lowercase().orEmpty()
            return when {
                lang.startsWith("uk") -> "Відео не знайдено на Zetflix"
                lang.startsWith("ru") -> "Видео не найдено на Zetflix"
                else -> "Video not found on Zetflix"
            }
        }
}
