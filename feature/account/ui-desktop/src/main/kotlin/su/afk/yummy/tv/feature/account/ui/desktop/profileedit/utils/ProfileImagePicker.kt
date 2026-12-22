package su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Base64
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState

internal fun chooseProfileImage(
    kind: ProfileImageKind,
    onEvent: (ProfileEditState.Event) -> Unit,
    dialogTitle: String,
    filterLabel: String,
) {
    val chooser = JFileChooser().apply {
        this.dialogTitle = dialogTitle
        fileFilter = FileNameExtensionFilter(filterLabel, "png", "jpg", "jpeg", "webp")
    }
    if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return
    val file: File = chooser.selectedFile ?: return
    val mime = when (file.extension.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "image/png"
    }
    runCatching { file.readBytes() }.onSuccess { bytes ->
        val preview = "data:$mime;base64,${Base64.getEncoder().encodeToString(bytes)}"
        onEvent(ProfileEditState.Event.ImageSelected(kind, bytes, preview))
    }
}
