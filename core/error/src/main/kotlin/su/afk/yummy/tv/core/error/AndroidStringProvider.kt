package su.afk.yummy.tv.core.error

import android.content.Context
import su.afk.yummy.tv.core.error.api.StringProvider

class AndroidStringProvider(
    private val context: Context
) : StringProvider {
    override fun get(resId: Int): String = context.getString(resId)
    override fun get(resId: Int, vararg args: Any): String = context.getString(resId, *args)
}
