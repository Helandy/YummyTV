package su.afk.yummy.tv.source.aniboom.data.source

import android.content.Context
import su.afk.yummy.tv.source.aniboom.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface AniboomMessages {
    val notFound: String
}

internal class AndroidAniboomMessages(
    private val context: Context,
) : AniboomMessages {
    override val notFound: String get() = context.getString(R.string.aniboom_not_found_message)
}
