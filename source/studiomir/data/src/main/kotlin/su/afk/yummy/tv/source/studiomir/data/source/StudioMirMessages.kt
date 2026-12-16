package su.afk.yummy.tv.source.studiomir.data.source

import android.content.Context
import su.afk.yummy.tv.source.studiomir.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface StudioMirMessages {
    val notFound: String
}

internal class AndroidStudioMirMessages(
    private val context: Context,
) : StudioMirMessages {
    override val notFound: String get() = context.getString(R.string.studiomir_not_found_message)
}
