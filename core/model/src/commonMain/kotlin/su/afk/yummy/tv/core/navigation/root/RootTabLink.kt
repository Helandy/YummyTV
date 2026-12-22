package su.afk.yummy.tv.core.navigation.root

/** Корневые вкладки, доступные через собственную схему приложения. */
fun rootTabForLink(appLinkHost: String?): RootTab? = when (appLinkHost) {
    "home" -> RootTab.HOME
    else -> null
}
