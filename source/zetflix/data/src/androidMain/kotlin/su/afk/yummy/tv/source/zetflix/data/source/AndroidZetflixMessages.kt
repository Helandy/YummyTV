package su.afk.yummy.tv.source.zetflix.data.source

import android.content.Context
import su.afk.yummy.tv.source.zetflix.data.R

internal class AndroidZetflixMessages(
    private val context: Context,
) : ZetflixMessages {
    override val notFound: String get() = context.getString(R.string.zetflix_not_found_message)
}
