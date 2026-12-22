package su.afk.yummy.tv.source.mikai.data.source

import android.content.Context
import su.afk.yummy.tv.source.mikai.data.R

internal class AndroidMikaiMessages(
    private val context: Context,
) : MikaiMessages {
    override val notFound: String get() = context.getString(R.string.mikai_not_found_message)
    override val regionBlocked: String get() = context.getString(R.string.mikai_region_blocked_message)
    override val subsSuffix: String get() = context.getString(R.string.mikai_subs_suffix)
}
