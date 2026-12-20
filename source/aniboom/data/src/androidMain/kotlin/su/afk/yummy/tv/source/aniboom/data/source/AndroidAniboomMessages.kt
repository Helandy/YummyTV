package su.afk.yummy.tv.source.aniboom.data.source

import android.content.Context
import su.afk.yummy.tv.source.aniboom.data.R

internal class AndroidAniboomMessages(
    private val context: Context,
) : AniboomMessages {
    override val notFound: String get() = context.getString(R.string.aniboom_not_found_message)
}
