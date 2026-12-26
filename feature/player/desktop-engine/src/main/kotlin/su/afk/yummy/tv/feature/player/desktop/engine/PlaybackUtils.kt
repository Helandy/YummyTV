package su.afk.yummy.tv.feature.player.desktop.engine

import java.net.URI

internal fun mediaUri(value: String): String {
    val uri = URI.create(value)
    require(uri.scheme?.lowercase() in listOf("https", "http", "file"))
    if (uri.scheme.equals("file", ignoreCase = true)) {
        require(uri.rawPath?.startsWith('/') == true)
        // File.toURI() даёт file:/path, а libvlc_media_new_location ожидает MRL file:///path.
        // Сохраняем исходное экранирование пути и сетевой адрес для UNC.
        val location = uri.toASCIIString().substringAfter(':')
        return if (location.startsWith("//")) "file:$location" else "file://$location"
    }
    require(!uri.host.isNullOrBlank())
    return uri.toASCIIString()
}

/** Natural end-of-media only; stop, error, and replacement never set this flag. */
internal fun PlaybackState.asCompleted(): PlaybackState = copy(
    playing = false,
    ready = false,
    positionSeconds = if (durationSeconds.isFinite() && durationSeconds > 0) durationSeconds else positionSeconds,
    completed = true,
)
