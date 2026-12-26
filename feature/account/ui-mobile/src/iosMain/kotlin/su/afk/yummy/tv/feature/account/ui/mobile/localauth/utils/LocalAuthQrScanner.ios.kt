@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package su.afk.yummy.tv.feature.account.ui.mobile.localauth.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ObjCAction
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.UIKit.UIApplication
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIBarButtonSystemItem
import platform.UIKit.UIColor
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UINavigationController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.navigationItem
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.objc.sel_registerName

@Stable
internal actual class LocalAuthQrScannerState(
    private val onScanned: (String) -> Unit,
    private val onFailed: () -> Unit,
) {
    actual val isPreparing: Boolean = false

    actual fun scan() {
        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
        if (device == null) {
            onFailed()
            return
        }
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> presentScanner(device)
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> onFailed()
            else -> {
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (granted) presentScanner(device) else onFailed()
                    }
                }
            }
        }
    }

    private fun presentScanner(device: AVCaptureDevice) {
        val presenter = findTopViewController()
        if (presenter == null) {
            onFailed()
            return
        }
        val controller = IosQrScannerViewController(
            device = device,
            onScanned = onScanned,
            onFailed = onFailed,
        )
        val nav = UINavigationController(rootViewController = controller).apply {
            modalPresentationStyle = UIModalPresentationFullScreen
        }
        presenter.presentViewController(nav, animated = true, completion = null)
    }
}

@Composable
internal actual fun rememberLocalAuthQrScanner(
    onScanned: (String) -> Unit,
    onFailed: () -> Unit,
): LocalAuthQrScannerState {
    val currentOnScanned by rememberUpdatedState(onScanned)
    val currentOnFailed by rememberUpdatedState(onFailed)
    return remember {
        LocalAuthQrScannerState(
            onScanned = { currentOnScanned(it) },
            onFailed = { currentOnFailed() },
        )
    }
}

private class IosQrScannerViewController(
    private val device: AVCaptureDevice,
    private val onScanned: (String) -> Unit,
    private val onFailed: () -> Unit,
) : UIViewController(nibName = null, bundle = null) {
    private var captureSession: AVCaptureSession? = null
    private var previewLayer: AVCaptureVideoPreviewLayer? = null
    private var metadataDelegate: AVCaptureMetadataOutputObjectsDelegateProtocol? = null
    private var delivered: Boolean = false

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.blackColor
        title = "QR"
        navigationItem.leftBarButtonItem = UIBarButtonItem(
            barButtonSystemItem = UIBarButtonSystemItem.UIBarButtonSystemItemCancel,
            target = this,
            action = sel_registerName("onCancelTapped"),
        )

        val session = AVCaptureSession()
        val input = runCatching {
            AVCaptureDeviceInput.deviceInputWithDevice(device, error = null)
        }.getOrNull()
        if (input == null || !session.canAddInput(input)) {
            dismissViewControllerAnimated(true) { onFailed() }
            return
        }
        session.addInput(input)

        val output = AVCaptureMetadataOutput()
        if (!session.canAddOutput(output)) {
            dismissViewControllerAnimated(true) { onFailed() }
            return
        }
        session.addOutput(output)

        val delegate = object : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {
            override fun captureOutput(
                output: AVCaptureOutput,
                didOutputMetadataObjects: List<*>,
                fromConnection: AVCaptureConnection,
            ) {
                if (delivered) return
                val codeObj = didOutputMetadataObjects
                    .firstOrNull { it is AVMetadataMachineReadableCodeObject }
                    as? AVMetadataMachineReadableCodeObject ?: return
                val raw = codeObj.stringValue?.takeIf(String::isNotBlank) ?: return
                delivered = true
                session.stopRunning()
                dismissViewControllerAnimated(true) {
                    onScanned(raw)
                }
            }
        }
        metadataDelegate = delegate
        output.setMetadataObjectsDelegate(delegate, queue = dispatch_get_main_queue())
        output.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)

        val layer = AVCaptureVideoPreviewLayer(session = session).apply {
            videoGravity = AVLayerVideoGravityResizeAspectFill
            frame = view.layer.bounds
        }
        view.layer.addSublayer(layer)
        previewLayer = layer
        captureSession = session
        session.startRunning()
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        previewLayer?.frame = view.layer.bounds
    }

    override fun viewWillDisappear(animated: Boolean) {
        super.viewWillDisappear(animated)
        captureSession?.stopRunning()
    }

    @ObjCAction
    fun onCancelTapped() {
        captureSession?.stopRunning()
        dismissViewControllerAnimated(true, completion = null)
    }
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
