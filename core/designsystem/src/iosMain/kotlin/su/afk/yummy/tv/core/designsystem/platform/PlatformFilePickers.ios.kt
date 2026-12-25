@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.darwin.NSObject

@Composable
actual fun rememberOpenDocumentTreePicker(onResult: (String?) -> Unit): () -> Unit {
    val currentOnResult = rememberUpdatedState(onResult)
    val holder = remember { DocumentTreePickerDelegateHolder() }
    return remember {
        {
            val presenter = findTopViewController()
            if (presenter == null) {
                currentOnResult.value(null)
            } else {
                val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                    override fun documentPicker(
                        controller: UIDocumentPickerViewController,
                        didPickDocumentsAtURLs: List<*>,
                    ) {
                        holder.activeDelegate = null
                        val pickedUrl = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                        currentOnResult.value(pickedUrl?.absoluteString)
                    }

                    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                        holder.activeDelegate = null
                        currentOnResult.value(null)
                    }
                }
                holder.activeDelegate = delegate
                val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeFolder)).apply {
                    allowsMultipleSelection = false
                    this.delegate = delegate
                }
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}

private class DocumentTreePickerDelegateHolder {
    var activeDelegate: UIDocumentPickerDelegateProtocol? = null
}

private fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val window = scenes.asSequence()
        .mapNotNull { it as? UIWindowScene }
        .flatMap { it.windows.asSequence() }
        .mapNotNull { it as? UIWindow }
        .firstOrNull { it.isKeyWindow() }
        ?: UIApplication.sharedApplication.keyWindow
    var top = window?.rootViewController ?: return null
    while (top.presentedViewController != null) {
        top = top.presentedViewController!!
    }
    return top
}
