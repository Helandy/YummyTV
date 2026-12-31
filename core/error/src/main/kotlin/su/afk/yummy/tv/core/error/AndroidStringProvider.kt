// Синхронный провайдер строк для Compose Resources.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.core.error

import android.content.Context
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.error.api.StringProvider
import org.jetbrains.compose.resources.getString as resolveString

class AndroidStringProvider(private val context: Context) : StringProvider {
    override fun getString(resource: StringResource): String = runBlocking { resolveString(resource) }
    override fun getString(
        resource: StringResource,
        vararg args: Any,
    ): String = runBlocking { resolveString(resource, *args) }

    override fun get(resId: Int): String = context.getString(resId)
    override fun get(
        resId: Int,
        vararg args: Any,
    ): String = context.getString(resId, *args)
}
