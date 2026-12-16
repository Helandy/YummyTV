package su.afk.yummy.tv.source.ailiberty.data.source

import android.content.Context
import su.afk.yummy.tv.source.ailiberty.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface AiLibertyMessages {
    val notFound: String
}

internal class AndroidAiLibertyMessages(
    private val context: Context,
) : AiLibertyMessages {
    override val notFound: String get() = context.getString(R.string.ailiberty_not_found_message)
}
