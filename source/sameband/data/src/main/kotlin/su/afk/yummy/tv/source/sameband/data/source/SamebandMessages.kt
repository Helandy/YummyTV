package su.afk.yummy.tv.source.sameband.data.source

import android.content.Context
import su.afk.yummy.tv.source.sameband.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface SamebandMessages {
    val notFound: String
}

internal class AndroidSamebandMessages(
    private val context: Context,
) : SamebandMessages {
    override val notFound: String get() = context.getString(R.string.sameband_not_found_message)
}
