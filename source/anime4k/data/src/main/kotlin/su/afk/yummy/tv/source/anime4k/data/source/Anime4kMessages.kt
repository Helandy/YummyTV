package su.afk.yummy.tv.source.anime4k.data.source

import android.content.Context
import su.afk.yummy.tv.source.anime4k.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface Anime4kMessages {
    val rateLimited: String
    val notFound: String
}

internal class AndroidAnime4kMessages(
    private val context: Context,
) : Anime4kMessages {
    override val rateLimited: String get() = context.getString(R.string.anime4k_rate_limited_message)
    override val notFound: String get() = context.getString(R.string.anime4k_not_found_message)
}
