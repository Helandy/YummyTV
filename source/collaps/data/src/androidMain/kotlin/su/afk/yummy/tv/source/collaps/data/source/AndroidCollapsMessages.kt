package su.afk.yummy.tv.source.collaps.data.source

import android.content.Context
import su.afk.yummy.tv.source.collaps.data.R

internal class AndroidCollapsMessages(
    private val context: Context,
) : CollapsMessages {
    override val notFound: String get() = context.getString(R.string.collaps_not_found_message)
}
