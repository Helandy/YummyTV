package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.domain.account.model.ProfileImageKind

@Composable
internal expect fun rememberProfileImagePickerHost(
    onImagePrepared: (kind: ProfileImageKind, bytes: ByteArray, previewUri: String) -> Unit,
    onPrepareFailed: () -> Unit,
): (ProfileImageKind) -> Unit
