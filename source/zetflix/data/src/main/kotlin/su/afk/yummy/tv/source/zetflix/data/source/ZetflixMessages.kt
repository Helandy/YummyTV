package su.afk.yummy.tv.source.zetflix.data.source

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import su.afk.yummy.tv.source.zetflix.data.R
import javax.inject.Inject

/** Локализованные сообщения Zetflix для отображения пользователю в плеере. */
internal interface ZetflixMessages {
    val notFound: String
}

internal class AndroidZetflixMessages @Inject constructor(
    @ApplicationContext private val context: Context,
) : ZetflixMessages {
    override val notFound: String get() = context.getString(R.string.zetflix_not_found_message)
}
