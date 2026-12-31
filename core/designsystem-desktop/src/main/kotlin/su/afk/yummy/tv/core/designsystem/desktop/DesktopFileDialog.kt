package su.afk.yummy.tv.core.designsystem.desktop

import java.awt.Component
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import javax.swing.JFileChooser

/**
 * Платформенные диалоги выбора файлов и каталогов для Desktop, вынесенные из Composable-экранов.
 */
object DesktopFileDialog {
    fun pickFileUri(title: String): String? {
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        return try {
            dialog.isVisible = true
            dialog.file?.let { File(dialog.directory, it).toURI().toASCIIString() }
        } finally {
            dialog.dispose()
        }
    }

    fun pickSaveFileUri(
        title: String,
        fileName: String,
    ): String? {
        val chooser = JFileChooser().apply {
            dialogTitle = title
            selectedFile = File(fileName)
        }
        return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile.toURI().toASCIIString()
        } else {
            null
        }
    }

    /** Hand a local file to the native sharing client or the system file clipboard. */
    fun shareFile(uriString: String) {
        val file = File(URI(uriString)).canonicalFile
        require(file.isFile)
        val os = System.getProperty("os.name")
        val command = when {
            os.startsWith("Mac") -> listOf("/usr/bin/open", "-b", "com.apple.mail", file.path)
            os.startsWith("Linux") -> listOf("xdg-email", "--attach", file.path)
            else -> null
        }
        if (command != null && runCatching { ProcessBuilder(command).start() }.isSuccess) return
        val flavor = java.awt.datatransfer.DataFlavor.javaFileListFlavor
        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
            object : java.awt.datatransfer.Transferable {
                override fun getTransferDataFlavors() = arrayOf(flavor)
                override fun isDataFlavorSupported(value: java.awt.datatransfer.DataFlavor) = value == flavor
                override fun getTransferData(value: java.awt.datatransfer.DataFlavor): Any {
                    if (value != flavor) throw java.awt.datatransfer.UnsupportedFlavorException(value)
                    return listOf(file)
                }
            },
            null,
        )
    }

    fun openFileUri(uriString: String) {
        val file = File(URI(uriString))
        if (java.awt.Desktop.isDesktopSupported()) java.awt.Desktop.getDesktop().open(file)
    }

    fun pickDirectory(
        initialPath: String,
        parent: Component? = null,
    ): String? {
        val picker = JFileChooser(initialPath).apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }
        return if (picker.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            picker.selectedFile.absolutePath
        } else {
            null
        }
    }
}
