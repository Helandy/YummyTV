package su.afk.yummy.tv.feature.player.desktop.engine

/**
 * Снимок очередного видеокадра VLC в формате BGRA (`RV32`, 4 байта на пиксель).
 * [sequence] монотонно увеличивается на каждом кадре, чтобы UI мог отличать новые кадры
 * без поэлементного сравнения буфера.
 */
class VideoFrame(
    val width: Int,
    val height: Int,
    val bgra: ByteArray,
    val sequence: Long,
)
