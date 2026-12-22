package su.afk.yummy.tv.feature.library.utils

import su.afk.yummy.tv.core.model.text.UiText

internal data class ListTransferErrorUi(
    val context: UiText? = null,
    val message: UiText,
    val canRetry: Boolean = false,
)
