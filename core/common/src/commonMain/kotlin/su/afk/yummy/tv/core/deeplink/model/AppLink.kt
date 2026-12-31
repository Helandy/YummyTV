package su.afk.yummy.tv.core.deeplink.model

data class AppLink(
    val scheme: String?,
    val host: String?,
) {
    val appLinkHost: String? get() = host.takeIf { scheme == "yummytv" }
}
