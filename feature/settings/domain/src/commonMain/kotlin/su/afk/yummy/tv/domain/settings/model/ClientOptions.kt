package su.afk.yummy.tv.domain.settings.model

import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle

data class ClientOptions(
    val theme: String = "themeDark",
    val palette: AppTheme = AppTheme.WARM_AMBER,
    val cardSize: Int = 168,
    val posterSize: String = "big",
    val language: String = "ru",
    val downloadFolder: String,
    val mirrorBaseUrl: String = "",
    val mirrorHeaderName: String = "",
    val mirrorToken: String = "",
    val applicationToken: String = "",
    val interfaceLanguage: String = "system",
) {
    fun backgroundStyle(): BackgroundStyle = when (theme) {
        "themeLight" -> BackgroundStyle.LIGHT
        "themeDark" -> BackgroundStyle.DARK
        "themeAmoled" -> BackgroundStyle.AMOLED
        else -> BackgroundStyle.SYSTEM
    }

    fun validate() {
        require(theme in themes && cardSize in 116..280 && posterSize in qualities && language in languages)
        require(interfaceLanguage in interfaceLanguages)
        require(palette in palettes)
        require(mirrorToken.none { it.isISOControl() } && applicationToken.none { it.isISOControl() })
        require(mirrorHeaderName.isEmpty() || mirrorHeaderName.matches(Regex("[A-Za-z0-9_-]+")))
        require(mirrorToken.isEmpty() || (mirrorHeaderName.isNotEmpty() && mirrorBaseUrl.isNotEmpty()))
    }

    companion object {
        val themes = listOf("themeSystem", "themeDark", "themeAmoled", "themeLight")
        val palettes = AppTheme.entries.filter { it != AppTheme.DYNAMIC }
        val qualities = listOf("small", "medium", "big")
        val languages = listOf("ru", "en", "uk")
        val interfaceLanguages = listOf("system") + languages
    }

    override fun toString(): String =
        "ClientOptions(theme=$theme, palette=$palette, cardSize=$cardSize, posterSize=$posterSize, language=$language)"
}

fun BackgroundStyle.toClientTheme(): String = when (this) {
    BackgroundStyle.LIGHT -> "themeLight"
    BackgroundStyle.DARK -> "themeDark"
    BackgroundStyle.AMOLED -> "themeAmoled"
    BackgroundStyle.SYSTEM -> "themeSystem"
}
