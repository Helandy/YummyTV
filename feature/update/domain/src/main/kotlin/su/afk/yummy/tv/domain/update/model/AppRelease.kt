package su.afk.yummy.tv.domain.update.model

/**
 * Опубликованный релиз приложения: версия без префикса тега (`v`), список изменений
 * и прямая ссылка на APK. У pre-release версия с суффиксом `-beta`, чтобы стабильная той же версии считалась новее.
 */
data class AppRelease(
    val version: String,
    val changelog: String,
    val apkUrl: String,
    val isPrerelease: Boolean = false,
    val updatesCount: Int = 1,
)
