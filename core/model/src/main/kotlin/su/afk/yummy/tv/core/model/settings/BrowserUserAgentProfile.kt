package su.afk.yummy.tv.core.model.settings

private val CHROME_MAJOR_VERSIONS = 145..158

private val ANDROID_DEVICES = listOf(
    "Linux; Android 10; K",
    "Linux; Android 14; Pixel 8",
    "Linux; Android 15; Pixel 8 Pro",
    "Linux; Android 15; Pixel 9",
    "Linux; Android 14; SM-S918B",
    "Linux; Android 15; SM-S928B",
)

/**
 * User-Agent, под которым приложение ходит к балансерам и их CDN (кроме Alloha, у которой свой
 * отпечаток сессии).
 *
 * Это закрытый список из 3 проверенных профилей, а не свободный текст: CDN принимает не любой
 * «браузерный» UA. okcdn (CVH) на живой ссылке отвечает `400` на Chrome под macOS, Safari, Firefox,
 * `okhttp`, пустой UA и Chrome под Android без `Mobile`; все профили ниже проверены тем же замером
 * и получают `206`. Внутри каждого профиля поддерживается пул версий Chrome (`145..158`), чтобы
 * трафик пользователей не выглядел как одна идентичная строка UA.
 * Добавлять сюда варианты можно только после такой проверки (методика — `docs/cvh-player.md`).
 */
enum class BrowserUserAgentProfile(val userAgents: List<String>) {
    /** По умолчанию. */
    WINDOWS_CHROME(
        CHROME_MAJOR_VERSIONS.map { version ->
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/$version.0.0.0 Safari/537.36"
        },
    ),
    LINUX_CHROME(
        CHROME_MAJOR_VERSIONS.map { version ->
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/$version.0.0.0 Safari/537.36"
        },
    ),
    ANDROID_CHROME(
        CHROME_MAJOR_VERSIONS.mapIndexed { index, version ->
            val device = ANDROID_DEVICES[index % ANDROID_DEVICES.size]
            "Mozilla/5.0 ($device) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/$version.0.0.0 Mobile Safari/537.36"
        },
    ),
    ;

    fun userAgent(seed: Int): String = userAgents[Math.floorMod(seed, userAgents.size)]

    companion object {
        val DEFAULT = WINDOWS_CHROME
    }
}
