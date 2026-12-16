package su.afk.yummy.tv.source.dreamerscast.data.source

import android.content.Context
import su.afk.yummy.tv.source.dreamerscast.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface DreamerscastMessages {
    val notFound: String
}

internal class AndroidDreamerscastMessages(
    private val context: Context,
) : DreamerscastMessages {
    override val notFound: String get() = context.getString(R.string.dreamerscast_not_found_message)
}
