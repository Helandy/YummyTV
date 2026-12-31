package su.afk.yummy.tv.core.platformactions

class NoOpPlatformActions : PlatformActions {
    override fun openUrl(url: String) = Unit
    override fun shareText(
        text: String,
        title: String?,
    ) = Unit
    override fun copyToClipboard(
        text: String,
        label: String?,
    ) = Unit
    override fun showToast(message: String) = Unit
}
