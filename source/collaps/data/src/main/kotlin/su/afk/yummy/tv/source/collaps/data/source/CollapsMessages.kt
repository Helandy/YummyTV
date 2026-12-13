package su.afk.yummy.tv.source.collaps.data.source

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import su.afk.yummy.tv.source.collaps.data.R
import javax.inject.Inject

/** Локализованные сообщения Collaps для отображения пользователю в плеере. */
internal interface CollapsMessages {
    val notFound: String
}

internal class AndroidCollapsMessages @Inject constructor(
    @ApplicationContext private val context: Context,
) : CollapsMessages {
    override val notFound: String get() = context.getString(R.string.collaps_not_found_message)
}
