package su.afk.yummy.tv.source.anistar.data.source

import android.content.Context
import su.afk.yummy.tv.source.anistar.data.R

internal class AndroidAnistarMessages(
    private val context: Context,
) : AnistarMessages {
    override val notFound: String get() = context.getString(R.string.anistar_not_found_message)
}
