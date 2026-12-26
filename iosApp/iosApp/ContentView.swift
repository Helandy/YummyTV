import SwiftUI
import UIKit
import YummyKit

/// Контейнер поверх ComposeUIViewController, применяющий политику ориентации и системных баров плеера.
final class PlayerHostViewController: UIViewController {
    private let composeVC: UIViewController

    init(bridges: IosPlatformBridges) {
        self.composeVC = MainViewControllerKt.MainViewController(bridges: bridges)
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        addChild(composeVC)
        composeVC.view.frame = view.bounds
        composeVC.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(composeVC.view)
        composeVC.didMove(toParent: self)

        IosPlayerWindowState.shared.setOnPolicyChanged { [weak self] in
            DispatchQueue.main.async {
                self?.applyPlayerWindowPolicy()
            }
        }
    }

    deinit {
        IosPlayerWindowState.shared.setOnPolicyChanged(listener: nil)
    }

    override var prefersStatusBarHidden: Bool {
        IosPlayerWindowState.shared.hideSystemBars
    }

    override var prefersHomeIndicatorAutoHidden: Bool {
        IosPlayerWindowState.shared.hideSystemBars
    }

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask {
        guard IosPlayerWindowState.shared.isPlayerActive else {
            return .allButUpsideDown
        }
        switch IosPlayerWindowState.shared.orientationCode {
        case 1:
            return .landscape
        case 2:
            return .portrait
        default:
            return .allButUpsideDown
        }
    }

    private func applyPlayerWindowPolicy() {
        setNeedsStatusBarAppearanceUpdate()
        setNeedsUpdateOfHomeIndicatorAutoHidden()
        if #available(iOS 16.0, *) {
            setNeedsUpdateOfSupportedInterfaceOrientations()
            if let windowScene = view.window?.windowScene {
                let mask = supportedInterfaceOrientations
                windowScene.requestGeometryUpdate(.iOS(interfaceOrientations: mask)) { _ in }
            }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    let bridges: IosPlatformBridges

    func makeUIViewController(context: Context) -> UIViewController {
        PlayerHostViewController(bridges: bridges)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    let bridges: IosPlatformBridges

    var body: some View {
        ComposeView(bridges: bridges)
            .ignoresSafeArea()
    }
}
