package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.delay

/** Select the highest available stream within the requested limit. */
internal fun selectDownloadStream(
    lines: List<String>,
    limit: Int,
): Int? = lines.mapNotNull { line ->
    val parts = line.split(',')
    val id = parts.firstOrNull()?.toIntOrNull() ?: return@mapNotNull null
    val height = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
    if (height in 1..limit) id to height else null
}.maxByOrNull { it.second }?.first

/** Probe only direct network streams. Stop the child on timeout or queue cancellation. */
internal suspend fun probeVideoLines(
    executable: String,
    link: String,
): List<String> {
    val probe = ProcessBuilder(
        executable, "-v", "error", "-protocol_whitelist", "https,http,tls,tcp,crypto",
        "-rw_timeout", "15000000", "-select_streams", "v", "-show_entries", "stream=index,height",
        "-of", "csv=p=0", link,
    ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
    try {
        val started = System.nanoTime()
        while (probe.isAlive) {
            check(System.nanoTime() - started < 30_000_000_000L)
            delay(100)
        }
        check(probe.exitValue() == 0)
        return probe.inputStream.bufferedReader().use { it.readLines() }
    } finally {
        if (probe.isAlive) probe.destroyForcibly()
    }
}

internal suspend fun probeVideoStream(
    executable: String,
    link: String,
    height: Int,
): Int = checkNotNull(selectDownloadStream(probeVideoLines(executable, link), height))

internal fun streamHeights(lines: List<String>) = lines.mapNotNull {
    it.split(',').getOrNull(1)?.toIntOrNull()?.takeIf { value -> value > 0 }
}.distinct().sortedDescending()
