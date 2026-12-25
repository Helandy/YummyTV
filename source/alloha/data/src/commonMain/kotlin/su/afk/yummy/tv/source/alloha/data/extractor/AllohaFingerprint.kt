// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import kotlin.math.floor
import kotlin.random.Random

internal data class AllohaDeviceTraits(
    val userAgent: String,
    val timeZone: String,
    val screenLong: Int,
    val screenShort: Int,
    val language: String,
    val deviceMemoryGb: Double,
    val cores: Int,
    val canvas: String,
    val webglRenderer: String,
    val audioLength: Int = AUDIO_LENGTH,
)

internal const val AUDIO_LENGTH = 44_100

private val VERSION_GROUP = Regex("""\d+(?:[._]\d+)+""")

internal fun allohaFingerprint(traits: AllohaDeviceTraits): String {
    val values = listOf(
        traits.userAgent.replace(VERSION_GROUP, ""),
        traits.timeZone,
        "${traits.screenLong}x${traits.screenShort}",
        traits.language,
        jsNumber(traits.deviceMemoryGb),
        traits.cores.toString(),
        traits.canvas,
        traits.webglRenderer,
        traits.audioLength.toString(),
    )
    return allohaSha256Hex(values.joinToString("||"))
}

internal fun jsNumber(value: Double): String =
    if (value == floor(value) && !value.isInfinite()) value.toLong().toString() else value.toString()

private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
private const val CANVAS_PREFIX = "data:image/png;base64,iVBORw0KGgo"
private const val CANVAS_BODY_CHARS = 1_800

internal fun allohaCanvasSample(seed: Long): String {
    val random = Random(seed)
    val body = CharArray(CANVAS_BODY_CHARS) { BASE64_ALPHABET[random.nextInt(BASE64_ALPHABET.length)] }
    return CANVAS_PREFIX + body.concatToString()
}

private val WEBGL_RENDERERS = listOf(
    "Google Inc. (ARM)|ANGLE (ARM, Mali-G52, OpenGL ES 3.2)",
    "Google Inc. (ARM)|ANGLE (ARM, Mali-G57 MC2, OpenGL ES 3.2)",
    "Google Inc. (ARM)|ANGLE (ARM, Mali-G31, OpenGL ES 3.2)",
    "Google Inc. (ARM)|ANGLE (ARM, Mali-G610, OpenGL ES 3.2)",
    "Google Inc. (Qualcomm)|ANGLE (Qualcomm, Adreno (TM) 610, OpenGL ES 3.2)",
    "Google Inc. (Qualcomm)|ANGLE (Qualcomm, Adreno (TM) 650, OpenGL ES 3.2)",
    "Google Inc. (Qualcomm)|ANGLE (Qualcomm, Adreno (TM) 730, OpenGL ES 3.2)",
    "Google Inc. (Imagination Technologies)|ANGLE (Imagination Technologies, PowerVR Rogue GE8320, OpenGL ES 3.2)",
)

internal fun allohaWebglRenderer(seed: Long): String {
    val mixed = seed xor (seed ushr 17)
    val size = WEBGL_RENDERERS.size.toLong()
    val index = (((mixed % size) + size) % size).toInt()
    return WEBGL_RENDERERS[index]
}
