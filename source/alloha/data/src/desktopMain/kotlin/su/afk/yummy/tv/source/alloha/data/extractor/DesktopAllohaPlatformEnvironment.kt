package su.afk.yummy.tv.source.alloha.data.extractor

import java.security.SecureRandom
import java.util.prefs.Preferences

private const val SEED_KEY = "seed"
private const val DEFAULT_DESKTOP_WIDTH = 1920
private const val DEFAULT_DESKTOP_HEIGHT = 1080
private const val DEFAULT_DESKTOP_RAM_BYTES = 8L * 1_073_741_824L

internal class DesktopAllohaPlatformEnvironment : AllohaPlatformEnvironment {

    private val seed: Long by lazy {
        runCatching {
            val prefs = Preferences.userRoot().node("su/afk/yummy/tv/alloha")
            val existing = prefs.get(SEED_KEY, null)?.toLongOrNull()
            if (existing != null) {
                existing
            } else {
                SecureRandom().nextLong().also {
                    prefs.put(SEED_KEY, it.toString())
                    prefs.flush()
                }
            }
        }.getOrElse { SecureRandom().nextLong() }
    }

    override val userAgent: String by lazy {
        val chromeVersion = ALLOHA_CHROME_VERSIONS[Math.floorMod(seed.toInt(), ALLOHA_CHROME_VERSIONS.size)]
        val osToken = desktopOsToken()
        "Mozilla/5.0 ($osToken) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeVersion Safari/537.36"
    }

    override val clientProfile: AllohaClientProfile by lazy {
        val maxMem = Runtime.getRuntime().maxMemory().takeIf { it > 0L && it != Long.MAX_VALUE }
            ?: DEFAULT_DESKTOP_RAM_BYTES
        buildAllohaClientProfile(
            seed = seed,
            userAgent = userAgent,
            cssWidth = DEFAULT_DESKTOP_WIDTH,
            cssHeight = DEFAULT_DESKTOP_HEIGHT,
            pixelRatio = 1.0,
            deviceMemoryGb = allohaMemoryBucketGb(maxMem),
            platform = desktopNavigatorPlatform(),
        )
    }

    override val appPackageName: String? = null

    private fun desktopOsToken(): String {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            "mac" in os -> "Macintosh; Intel Mac OS X 10_15_7"
            "win" in os -> "Windows NT 10.0; Win64; x64"
            else -> "X11; Linux x86_64"
        }
    }

    private fun desktopNavigatorPlatform(): String {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            "mac" in os -> "MacIntel"
            "win" in os -> "Win32"
            else -> "Linux x86_64"
        }
    }
}
