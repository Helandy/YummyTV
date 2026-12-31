package su.afk.yummy.tv.core.platformactions

/**
 * Платформенные системные действия для общих Compose Multiplatform экранов.
 */
interface PlatformActions {
    fun openUrl(url: String)
    fun shareText(
        text: String,
        title: String? = null,
    )
    fun copyToClipboard(
        text: String,
        label: String? = null,
    )
    fun showToast(message: String)
}
