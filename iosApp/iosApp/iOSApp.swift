// xcode: set sdk=iOS

import SwiftUI
import YummyKit

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    IosDeepLinkBridge.shared.onOpenUrl(url: url.absoluteString)
                }
        }
    }
}
