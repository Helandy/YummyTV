package su.afk.yummy.tv.source.alloha.data.extractor

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIScreen
import kotlin.random.Random

private const val SEED_KEY = "su.afk.yummy.tv.alloha.seed"

internal class IosAllohaPlatformEnvironment : AllohaPlatformEnvironment {

    private val seed: Long by lazy {
        val defaults = NSUserDefaults.standardUserDefaults
        val stored = defaults.stringForKey(SEED_KEY)?.toLongOrNull()
        if (stored != null) {
            stored
        } else {
            Random.nextLong().also {
                defaults.setObject(it.toString(), forKey = SEED_KEY)
            }
        }
    }

    override val userAgent: String by lazy {
        val size = ALLOHA_CHROME_VERSIONS.size
        val index = (((seed.toInt() % size) + size) % size)
        val chromeVersion = ALLOHA_CHROME_VERSIONS[index]
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 " +
            "(KHTML, like Gecko) CriOS/$chromeVersion Mobile/15E148 Safari/604.1"
    }

    @OptIn(ExperimentalForeignApi::class)
    override val clientProfile: AllohaClientProfile by lazy {
        val screen = UIScreen.mainScreen
        val (width, height) = screen.bounds.useContents {
            size.width.toInt().coerceAtLeast(375) to size.height.toInt().coerceAtLeast(667)
        }
        val pixelRatio = screen.scale.coerceAtLeast(1.0)
        val ramBytes = NSProcessInfo.processInfo.physicalMemory.toLong().coerceAtLeast(2L * 1_073_741_824L)
        buildAllohaClientProfile(
            seed = seed,
            userAgent = userAgent,
            cssWidth = width,
            cssHeight = height,
            pixelRatio = pixelRatio,
            deviceMemoryGb = allohaMemoryBucketGb(ramBytes),
            platform = "iPhone",
        )
    }

    override val appPackageName: String? = null
}
