package su.afk.yummy.tv.source.ailiberty.data.source

import android.content.Context
import su.afk.yummy.tv.source.ailiberty.data.R

internal class AndroidAiLibertyMessages(
    private val context: Context,
) : AiLibertyMessages {
    override val notFound: String get() = context.getString(R.string.ailiberty_not_found_message)
}
