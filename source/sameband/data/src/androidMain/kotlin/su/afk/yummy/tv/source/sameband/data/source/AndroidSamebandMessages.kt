package su.afk.yummy.tv.source.sameband.data.source

import android.content.Context
import su.afk.yummy.tv.source.sameband.data.R

internal class AndroidSamebandMessages(
    private val context: Context,
) : SamebandMessages {
    override val notFound: String get() = context.getString(R.string.sameband_not_found_message)
}
