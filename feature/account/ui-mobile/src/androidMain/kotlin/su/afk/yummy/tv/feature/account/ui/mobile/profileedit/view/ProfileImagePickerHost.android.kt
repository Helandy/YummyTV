package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils.prepareProfileImage

@Composable
internal actual fun rememberProfileImagePickerHost(
    onImagePrepared: (kind: ProfileImageKind, bytes: ByteArray, previewUri: String) -> Unit,
    onPrepareFailed: () -> Unit,
): (ProfileImageKind) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPrepared by rememberUpdatedState(onImagePrepared)
    val currentOnFailed by rememberUpdatedState(onPrepareFailed)

    var pendingImageKind by remember { mutableStateOf<ProfileImageKind?>(null) }
    var cropRequest by remember { mutableStateOf<Pair<Uri, ProfileImageKind>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val kind = pendingImageKind
        pendingImageKind = null
        if (uri != null && kind != null) cropRequest = uri to kind
    }

    cropRequest?.let { (uri, kind) ->
        ProfileImageCropDialog(
            uri = uri,
            kind = kind,
            onDismiss = { cropRequest = null },
            onLoadFailed = {
                cropRequest = null
                currentOnFailed()
            },
            onCropped = { crop ->
                cropRequest = null
                scope.launch {
                    val bytes = prepareProfileImage(context, uri, kind, crop)
                    if (bytes != null) {
                        currentOnPrepared(kind, bytes, uri.toString())
                    } else {
                        currentOnFailed()
                    }
                }
            },
        )
    }

    return remember(picker) {
        { kind ->
            pendingImageKind = kind
            picker.launch(arrayOf("image/*", "application/octet-stream"))
        }
    }
}
