package su.afk.yummy.tv.source.animevost.data.source

import android.content.Context
import su.afk.yummy.tv.source.animevost.data.R

internal class AndroidAnimevostMessages(
    private val context: Context,
) : AnimevostMessages {
    override val notFound: String get() = context.getString(R.string.animevost_not_found_message)
}
