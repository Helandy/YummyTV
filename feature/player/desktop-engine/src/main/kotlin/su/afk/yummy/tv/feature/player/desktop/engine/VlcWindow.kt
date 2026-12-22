package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Callback
import com.sun.jna.Memory
import com.sun.jna.Pointer
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.SwingUtilities

internal fun interface LockFrame : Callback {
    fun lock(opaque: Pointer?, planes: Pointer): Pointer?
}

internal fun interface DisplayFrame : Callback {
    fun display(opaque: Pointer?, picture: Pointer?)
}

// На macOS libVLC без NSView воспроизводит звук, но не создаёт видеоокно.
internal class VlcWindow(private val onClose: () -> Unit) : AutoCloseable {
    private val width = 1280
    private val height = 720
    private val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    private val pixels = (image.raster.dataBuffer as DataBufferInt).data
    private val buffer = Memory(pixels.size * 4L + 32)
    private val aligned = buffer.align(32)
    private lateinit var frame: JFrame
    private val panel = object : JPanel() {
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val w = minOf(this.width, this.height * image.width / image.height)
            val h = w * image.height / image.width
            synchronized(image) {
                g.drawImage(image, (this.width - w) / 2, (this.height - h) / 2, w, h, null)
            }
        }
    }

    // Держим сильные ссылки на callback до остановки декодера.
    private val lock = LockFrame { _, planes ->
        planes.setPointer(0, aligned)
        null
    }
    private val display = DisplayFrame { _, _ ->
        synchronized(image) { aligned.read(0, pixels, 0, pixels.size) }
        panel.repaint()
    }

    fun attach(vlc: Vlc, handle: Pointer) {
        SwingUtilities.invokeAndWait {
            frame = JFrame("YummyTV").apply {
                defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE
                addWindowListener(object : WindowAdapter() {
                    override fun windowClosing(e: WindowEvent) = onClose()
                })
                panel.preferredSize = Dimension(960, 540)
                panel.background = Color.BLACK
                contentPane = panel
                pack()
                setLocationRelativeTo(null)
                isVisible = true
            }
        }
        vlc.libvlc_video_set_callbacks(handle, lock, null, display, null)
        vlc.libvlc_video_set_format(handle, "RV32", width, height, width * 4)
    }

    fun fullscreen() = SwingUtilities.invokeLater {
        val screen = frame.graphicsConfiguration.device
        screen.fullScreenWindow = if (screen.fullScreenWindow === frame) null else frame
    }

    override fun close() {
        if (::frame.isInitialized) SwingUtilities.invokeLater { frame.dispose() }
        buffer.close()
    }
}
