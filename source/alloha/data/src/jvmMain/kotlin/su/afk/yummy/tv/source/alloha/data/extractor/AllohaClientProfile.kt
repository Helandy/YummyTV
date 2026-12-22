package su.afk.yummy.tv.source.alloha.data.extractor

import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

/**
 * Who this install looks like to Alloha: the fingerprint for `Borth` and the same screen/platform numbers for the
 * `/events` and `/stat` reports, so the three tell one story. Generated once per install and reused: the site's own
 * player keeps one fingerprint per browser, and a client that changes it on every launch looks like a bot farm.
 */
internal data class AllohaClientProfile(
    val fingerprint: String,
    val screenWidth: Int,
    val screenHeight: Int,
    val windowWidth: Int,
    val windowHeight: Int,
    val pixelRatio: Double,
    val platform: String,
)

/** Платформенное окружение клиента Alloha (User-Agent, профиль устройства, имя Android-пакета). */
internal interface AllohaPlatformEnvironment {
    val userAgent: String
    val clientProfile: AllohaClientProfile
    val appPackageName: String?
}

internal const val ALLOHA_LANGUAGE = "ru-RU"
private const val MAX_DEVICE_MEMORY_GB = 8.0
private const val MIN_DEVICE_MEMORY_GB = 0.25
private const val BYTES_PER_GB = 1_073_741_824.0
private const val PLAYER_ASPECT_HEIGHT = 9
private const val PLAYER_ASPECT_WIDTH = 16

/** Реальные релизные версии Chrome/WebView: выбирается одна на установку по seed. */
internal val ALLOHA_CHROME_VERSIONS = listOf(
    "131.0.6778.200",
    "132.0.6834.163",
    "133.0.6943.137",
    "134.0.6998.135",
    "135.0.7049.111",
    "136.0.7103.125",
)

internal fun allohaMemoryBucketGb(totalBytes: Long): Double {
    val gb = totalBytes / BYTES_PER_GB
    var bucket = MIN_DEVICE_MEMORY_GB
    while (bucket * 2 <= gb && bucket < MAX_DEVICE_MEMORY_GB) bucket *= 2
    return bucket
}

internal fun buildAllohaClientProfile(
    seed: Long,
    userAgent: String,
    cssWidth: Int,
    cssHeight: Int,
    pixelRatio: Double,
    deviceMemoryGb: Double,
    platform: String,
): AllohaClientProfile {
    val longSide = max(cssWidth, cssHeight)
    val shortSide = min(cssWidth, cssHeight)
    val traits = AllohaDeviceTraits(
        userAgent = userAgent,
        timeZone = TimeZone.getDefault().id,
        screenLong = longSide,
        screenShort = shortSide,
        language = ALLOHA_LANGUAGE,
        deviceMemoryGb = deviceMemoryGb,
        cores = Runtime.getRuntime().availableProcessors(),
        canvas = allohaCanvasSample(seed),
        webglRenderer = allohaWebglRenderer(seed),
    )
    return AllohaClientProfile(
        fingerprint = allohaFingerprint(traits),
        screenWidth = cssWidth,
        screenHeight = cssHeight,
        windowWidth = cssWidth,
        windowHeight = cssWidth * PLAYER_ASPECT_HEIGHT / PLAYER_ASPECT_WIDTH,
        pixelRatio = pixelRatio,
        platform = platform,
    )
}
