package su.afk.yummy.tv.core.error.api

import org.jetbrains.compose.resources.StringResource

interface StringProvider {
    fun getString(resource: StringResource): String
    fun get(resId: Int): String
    fun get(resId: Int, vararg args: Any): String
}