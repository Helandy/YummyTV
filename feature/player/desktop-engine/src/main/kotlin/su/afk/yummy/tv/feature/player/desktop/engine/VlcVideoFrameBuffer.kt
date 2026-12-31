package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Callback
import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

internal fun interface SetupFormat : Callback {
    fun setup(
        opaque: PointerByReference?,
        chroma: Pointer,
        width: IntByReference,
        height: IntByReference,
        pitches: IntByReference,
        lines: IntByReference,
    ): Int
}

internal fun interface CleanupFormat : Callback {
    fun cleanup(opaque: Pointer?)
}

internal fun interface LockFrame : Callback {
    fun lock(
        opaque: Pointer?,
        planes: Pointer,
    ): Pointer?
}

internal fun interface DisplayFrame : Callback {
    fun display(
        opaque: Pointer?,
        picture: Pointer?,
    )
}

/**
 * Приёмник кадров libVLC (RV32 / BGRA) с двойной буферизацией для отрисовки внутри Compose.
 * Автоматически подстраивает размер буфера под разрешение потока через `libvlc_video_set_format_callbacks`.
 */
internal class VlcVideoFrameBuffer(
    private val maxWidth: Int = MAX_WIDTH,
    private val maxHeight: Int = MAX_HEIGHT,
) : AutoCloseable {
    private val _frames = MutableStateFlow<VideoFrame?>(null)
    val frames: StateFlow<VideoFrame?> = _frames.asStateFlow()

    private val lockGuard = Any()
    private val sequence = AtomicLong(0L)

    @Volatile
    private var closed = false
    private var width = 0
    private var height = 0
    private var byteCount = 0
    private var nativeBuffer: Memory? = null
    private var aligned: Pointer? = null
    private var buffers: Array<ByteArray>? = null
    private var backIndex = 0

    // Сильные ссылки на JNA callback-и на всё время жизни декодера.
    private val setupCallback = SetupFormat { _, chroma, wRef, hRef, pitchesRef, linesRef ->
        val rawW = wRef.value.takeIf { it > 0 } ?: DEFAULT_WIDTH
        val rawH = hRef.value.takeIf { it > 0 } ?: DEFAULT_HEIGHT
        val (targetW, targetH) = clampDimensions(rawW, rawH, maxWidth, maxHeight)
        synchronized(lockGuard) {
            if (closed) return@SetupFormat 0
            allocateLocked(targetW, targetH)
        }
        chroma.write(0, RV32_CHROMA, 0, RV32_CHROMA.size)
        wRef.value = targetW
        hRef.value = targetH
        pitchesRef.value = targetW * BYTES_PER_PIXEL
        linesRef.value = targetH
        1
    }

    private val cleanupCallback = CleanupFormat { _ ->
        // Память освобождается в close(), чтобы избежать гонки с последним кадром в UI.
    }

    private val lockCallback = LockFrame { _, planes ->
        synchronized(lockGuard) {
            val ptr = aligned ?: return@LockFrame null
            planes.setPointer(0, ptr)
        }
        null
    }

    private val displayCallback = DisplayFrame { _, _ ->
        val frame = synchronized(lockGuard) {
            val ptr = aligned
            val pair = buffers
            val size = byteCount
            val hasValidBuffer = ptr != null && pair != null && size > 0
            if (closed || !hasValidBuffer) return@DisplayFrame
            val dst = checkNotNull(pair)[backIndex]
            backIndex = 1 - backIndex
            checkNotNull(ptr).read(0, dst, 0, size)
            VideoFrame(
                width = width,
                height = height,
                bgra = dst,
                sequence = sequence.incrementAndGet(),
            )
        }
        _frames.value = frame
    }

    fun attach(
        vlc: Vlc,
        handle: Pointer,
    ) {
        vlc.libvlc_video_set_format_callbacks(handle, setupCallback, cleanupCallback)
        vlc.libvlc_video_set_callbacks(handle, lockCallback, null, displayCallback, null)
    }

    fun clearFrame() {
        _frames.value = null
    }

    override fun close() {
        synchronized(lockGuard) {
            closed = true
            nativeBuffer?.close()
            nativeBuffer = null
            aligned = null
            buffers = null
            width = 0
            height = 0
            byteCount = 0
        }
        _frames.value = null
    }

    private fun allocateLocked(
        targetW: Int,
        targetH: Int,
    ) {
        val sameSize = width == targetW && height == targetH
        if (sameSize && nativeBuffer != null && buffers != null) return
        nativeBuffer?.close()
        val size = targetW * targetH * BYTES_PER_PIXEL
        val mem = Memory(size.toLong() + 32L)
        nativeBuffer = mem
        aligned = mem.align(32)
        buffers = arrayOf(ByteArray(size), ByteArray(size))
        backIndex = 0
        width = targetW
        height = targetH
        byteCount = size
    }

    internal companion object {
        private const val DEFAULT_WIDTH = 1280
        private const val DEFAULT_HEIGHT = 720
        private const val MAX_WIDTH = 1920
        private const val MAX_HEIGHT = 1080
        private const val BYTES_PER_PIXEL = 4
        private val RV32_CHROMA = byteArrayOf(
            'R'.code.toByte(),
            'V'.code.toByte(),
            '3'.code.toByte(),
            '2'.code.toByte(),
        )

        internal fun clampDimensions(
            rawW: Int,
            rawH: Int,
            maxW: Int,
            maxH: Int,
        ): Pair<Int, Int> {
            if (rawW <= maxW && rawH <= maxH) return rawW to rawH
            val scale = minOf(maxW.toDouble() / rawW.toDouble(), maxH.toDouble() / rawH.toDouble())
            val w = (rawW * scale).toInt().coerceAtLeast(2).let { it and 1.inv() }
            val h = (rawH * scale).toInt().coerceAtLeast(2).let { it and 1.inv() }
            return w to h
        }
    }
}
