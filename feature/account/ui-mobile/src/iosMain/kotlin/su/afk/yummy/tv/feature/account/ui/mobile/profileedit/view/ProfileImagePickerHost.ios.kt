package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import su.afk.yummy.tv.domain.account.model.ProfileImageKind

@Composable
internal actual fun rememberProfileImagePickerHost(
    onImagePrepared: (kind: ProfileImageKind, bytes: ByteArray, previewUri: String) -> Unit,
    onPrepareFailed: () -> Unit,
): (ProfileImageKind) -> Unit {
    val currentOnFailed by rememberUpdatedState(onPrepareFailed)
    return remember { { currentOnFailed() } }
}
