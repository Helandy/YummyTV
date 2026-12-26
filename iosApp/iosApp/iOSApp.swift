// xcode: set sdk=iOS

import SwiftUI
import YummyKit

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase
    @State private var hasActivatedOnce = false

    private let bridges: IosPlatformBridges = {
        #if DEBUG
        let isDebug = true
        #else
        let isDebug = false
        #endif
        return IosPlatformBridges(
            isDebug: isDebug,
            appMetricaBridge: AppMetricaBridgeImpl(),
            varioqubBridge: VarioqubBridgeImpl()
        )
    }()

    var body: some Scene {
        WindowGroup {
            ContentView(bridges: bridges)
                .onOpenURL { url in
                    IosDeepLinkBridge.shared.onOpenUrl(url: url.absoluteString)
                }
        }
        .onChange(of: scenePhase) { newPhase in
            guard newPhase == .active else { return }
            if hasActivatedOnce {
                IosLifecycleBridge.shared.onAppBecameActive()
            } else {
                hasActivatedOnce = true
            }
        }
    }
}
