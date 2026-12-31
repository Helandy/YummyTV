package su.afk.yummy.tv.core.error.api

import su.afk.yummy.tv.core.model.ErrorItem

class BasicErrorHandler(private val navigateToError: (ErrorItem) -> Unit) : ErrorHandler {
    override fun parse(
        t: Throwable,
        navigate: Boolean,
        retryKey: String?,
        owner: String?,
    ): ErrorItem {
        val item = ErrorItem(
            title = t::class.simpleName.orEmpty(),
            message = t.message.orEmpty(),
            retryKey = retryKey,
        )
        if (navigate) navigateToError(item)
        return item
    }
}
