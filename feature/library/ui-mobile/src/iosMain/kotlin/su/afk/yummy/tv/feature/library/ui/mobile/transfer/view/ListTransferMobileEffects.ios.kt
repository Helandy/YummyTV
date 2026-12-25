@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.feature.library.ui.mobile.transfer.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.useContents
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.getString
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.UniformTypeIdentifiers.UTTypeGZIP
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypeXML
import platform.darwin.NSObject
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_saved_path
import su.afk.yummy.tv.feature.library.resources.library_transfer_file_saved_toast
import su.afk.yummy.tv.feature.library.transfer.ListTransferState

@Composable
internal actual fun ListTransferMobileEffects(
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val delegateHolder = remember { IosTransferPickerDelegateHolder() }

    effect.collectAsEffect { item ->
        when (item) {
            ListTransferState.Effect.OpenImportFilePicker -> {
                val presenter = findTopViewController()
                if (presenter == null) {
                    onEvent(ListTransferState.Event.ImportPickerUnavailable)
                } else {
                    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                        override fun documentPicker(
                            controller: UIDocumentPickerViewController,
                            didPickDocumentsAtURLs: List<*>,
                        ) {
                            delegateHolder.activeDelegate = null
                            val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                            val uriString = url?.absoluteString
                            if (uriString != null) {
                                onEvent(ListTransferState.Event.ImportFileSelected(uriString))
                            }
                        }

                        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                            delegateHolder.activeDelegate = null
                        }
                    }
                    delegateHolder.activeDelegate = delegate
                    val picker = UIDocumentPickerViewController(
                        forOpeningContentTypes = listOf(UTTypeXML, UTTypeJSON, UTTypeGZIP, UTTypeData),
                        asCopy = true,
                    ).apply {
                        allowsMultipleSelection = false
                        this.delegate = delegate
                    }
                    presenter.presentViewController(picker, animated = true, completion = null)
                }
            }

            is ListTransferState.Effect.OpenExportFileSaver -> {
                val presenter = findTopViewController()
                if (presenter == null) {
                    onEvent(ListTransferState.Event.ExportSaverUnavailable)
                } else {
                    val fileName = item.fileName
                    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                        override fun documentPicker(
                            controller: UIDocumentPickerViewController,
                            didPickDocumentsAtURLs: List<*>,
                        ) {
                            delegateHolder.activeDelegate = null
                            val folderUrl = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                            val targetUrl = folderUrl?.URLByAppendingPathComponent(fileName)
                            val uriString = targetUrl?.absoluteString
                            if (uriString != null) {
                                onEvent(ListTransferState.Event.ExportDestinationSelected(uriString))
                            } else {
                                onEvent(ListTransferState.Event.ExportDestinationCancelled)
                            }
                        }

                        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                            delegateHolder.activeDelegate = null
                            onEvent(ListTransferState.Event.ExportDestinationCancelled)
                        }
                    }
                    delegateHolder.activeDelegate = delegate
                    val picker = UIDocumentPickerViewController(
                        forOpeningContentTypes = listOf(UTTypeFolder),
                    ).apply {
                        allowsMultipleSelection = false
                        this.delegate = delegate
                    }
                    presenter.presentViewController(picker, animated = true, completion = null)
                }
            }

            is ListTransferState.Effect.ShareExportFile -> {
                val presenter = findTopViewController()
                val fileUrl = NSURL.URLWithString(item.uriString) ?: NSURL.fileURLWithPath(item.uriString)
                if (presenter == null) {
                    onEvent(ListTransferState.Event.ExportSaveClicked)
                } else {
                    val activityController = UIActivityViewController(
                        activityItems = listOf(fileUrl),
                        applicationActivities = null,
                    )
                    activityController.popoverPresentationController?.let { popover ->
                        popover.sourceView = presenter.view
                        val bounds = presenter.view.bounds
                        popover.sourceRect = bounds.useContents {
                            CGRectMake(size.width / 2.0, size.height / 2.0, 0.0, 0.0)
                        }
                    }
                    presenter.presentViewController(activityController, animated = true, completion = null)
                }
            }

            is ListTransferState.Effect.ShowExportSavedToast -> {
                val savedPath = item.savedPath
                val text = if (savedPath != null) {
                    getString(Res.string.library_transfer_export_saved_path, savedPath)
                } else {
                    getString(Res.string.library_transfer_file_saved_toast)
                }
                showToast(text)
            }
        }
    }
}

private class IosTransferPickerDelegateHolder {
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
