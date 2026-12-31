package su.afk.yummy.tv.core.error.api

import org.jetbrains.compose.resources.StringResource

interface StringProvider {
    fun getString(resource: StringResource): String
    fun getString(
        resource: StringResource,
        vararg args: Any,
    ): String = getString(resource)
    fun get(resId: Int): String
    fun get(
        resId: Int,
        vararg args: Any,
    ): String
}
