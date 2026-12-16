package su.afk.yummy.tv.source.anilibria.data.source

import android.content.Context
import su.afk.yummy.tv.source.anilibria.data.R

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface AniLibriaMessages {
    val notFound: String
}

internal class AndroidAniLibriaMessages(
    private val context: Context,
) : AniLibriaMessages {
    override val notFound: String get() = context.getString(R.string.anilibria_not_found_message)
}
