package su.afk.yummy.tv.source.animebesst.data.source

import android.content.Context
import su.afk.yummy.tv.source.animebesst.data.R

internal class AndroidAnimebesstMessages(
    private val context: Context,
) : AnimebesstMessages {
    override val notFound: String get() = context.getString(R.string.animebesst_not_found_message)
}
