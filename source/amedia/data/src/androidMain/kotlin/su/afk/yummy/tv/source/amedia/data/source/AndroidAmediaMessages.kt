package su.afk.yummy.tv.source.amedia.data.source

import android.content.Context
import su.afk.yummy.tv.source.amedia.data.R

internal class AndroidAmediaMessages(
    private val context: Context,
) : AmediaMessages {
    override val notFound: String get() = context.getString(R.string.amedia_not_found_message)
}
