package su.afk.yummy.tv.source.alloha.data.extractor

import android.app.ActivityManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.security.SecureRandom
import kotlin.math.roundToInt

private const val PREFS_NAME = "alloha_client"
private const val SEED_KEY = "seed"
private const val TABLET_MIN_WIDTH_DP = 600
private const val FALLBACK_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:159.0) Gecko/20100101 Firefox/159.0"

internal class AndroidAllohaPlatformEnvironment(
    private val context: Context,
) : AllohaPlatformEnvironment {

    private val seed: Long by lazy {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(SEED_KEY)) {
            prefs.getLong(SEED_KEY, 0L)
        } else {
            SecureRandom().nextLong().also { prefs.edit().putLong(SEED_KEY, it).apply() }
        }
    }

    override val userAgent: String by lazy {
        val release = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() } ?: return@lazy FALLBACK_USER_AGENT
        val model = Build.MODEL?.takeIf { it.isNotBlank() } ?: return@lazy FALLBACK_USER_AGENT
        val buildId = Build.ID?.takeIf { it.isNotBlank() } ?: return@lazy FALLBACK_USER_AGENT
        val chromeVersion = ALLOHA_CHROME_VERSIONS[Math.floorMod(seed.toInt(), ALLOHA_CHROME_VERSIONS.size)]
        val cfg = context.resources.configuration
        val isTv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
        val isMobile = !isTv && cfg.smallestScreenWidthDp < TABLET_MIN_WIDTH_DP
        val mobileToken = if (isMobile) " Mobile" else ""
        "Mozilla/5.0 (Linux; Android $release; $model Build/$buildId; wv) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/$chromeVersion$mobileToken Safari/537.36"
    }

    override val clientProfile: AllohaClientProfile by lazy {
        val metrics = context.resources.displayMetrics
        val density = metrics.density.toDouble().takeIf { it > 0.0 } ?: 1.0
        val cssWidth = (metrics.widthPixels / density).roundToInt()
        val cssHeight = (metrics.heightPixels / density).roundToInt()
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.getMemoryInfo(info)
        buildAllohaClientProfile(
            seed = seed,
            userAgent = userAgent,
            cssWidth = cssWidth,
            cssHeight = cssHeight,
            pixelRatio = density,
            deviceMemoryGb = allohaMemoryBucketGb(info.totalMem),
            platform = navigatorPlatform(),
        )
    }

    override val appPackageName: String
        get() = context.packageName

    private fun navigatorPlatform(): String = when (Build.SUPPORTED_ABIS.firstOrNull()) {
        "arm64-v8a" -> "Linux armv81"
        "armeabi-v7a" -> "Linux armv7l"
        "x86_64" -> "Linux x86_64"
        "x86" -> "Linux i686"
        else -> "Linux armv81"
    }
}
