package su.afk.yummy.tv.source.anilibria.data.source

import android.content.Context
import su.afk.yummy.tv.source.anilibria.data.R

internal class AndroidAniLibriaMessages(
    private val context: Context,
) : AniLibriaMessages {
    override val notFound: String get() = context.getString(R.string.anilibria_not_found_message)
}
