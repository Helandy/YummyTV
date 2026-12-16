package su.afk.yummy.tv.source.anidub.data.source

import android.content.Context
import su.afk.yummy.tv.source.anidub.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface AniDubMessages {
    val notFound: String
}

internal class AndroidAniDubMessages(
    private val context: Context,
) : AniDubMessages {
    override val notFound: String get() = context.getString(R.string.anidub_not_found_message)
}
