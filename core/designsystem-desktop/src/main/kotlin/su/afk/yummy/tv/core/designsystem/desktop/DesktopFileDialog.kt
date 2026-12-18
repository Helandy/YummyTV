package su.afk.yummy.tv.core.designsystem.desktop

import java.awt.Component
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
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

    fun pickDirectory(initialPath: String, parent: Component? = null): String? {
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
