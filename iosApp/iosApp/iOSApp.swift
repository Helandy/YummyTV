// xcode: set sdk=iOS

import BackgroundTasks
import SwiftUI
import UserNotifications
import YummyKit

private let episodePushTaskIdentifier = "su.afk.yummy.ios.episode-push-refresh"

private final class IosNotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .list])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let deeplink = response.notification.request.content.userInfo["deeplink"] as? String {
            IosEpisodePushBridge.shared.onNotificationTapped(deeplink: deeplink)
        }
        completionHandler()
    }
}

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase
    @State private var hasActivatedOnce = false
    private let notificationDelegate = IosNotificationDelegate()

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

    init() {
        UNUserNotificationCenter.current().delegate = notificationDelegate
        BGTaskScheduler.shared.register(
            forTaskWithIdentifier: episodePushTaskIdentifier,
            using: nil
        ) { task in
            guard let refreshTask = task as? BGAppRefreshTask else {
                task.setTaskCompleted(success: false)
                return
            }
            Self.scheduleEpisodePushRefresh()
            refreshTask.expirationHandler = {
                refreshTask.setTaskCompleted(success: false)
            }
            IosEpisodePushBridge.shared.runBackgroundRefresh { success in
                refreshTask.setTaskCompleted(success: success.boolValue)
            }
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView(bridges: bridges)
                .onOpenURL { url in
                    IosDeepLinkBridge.shared.onOpenUrl(url: url.absoluteString)
                }
        }
        .onChange(of: scenePhase) { newPhase in
            switch newPhase {
            case .active:
                if hasActivatedOnce {
                    IosLifecycleBridge.shared.onAppBecameActive()
                } else {
                    hasActivatedOnce = true
                }
            case .background:
                Self.scheduleEpisodePushRefresh()
            default:
                break
            }
        }
    }

    private static func scheduleEpisodePushRefresh() {
        let request = BGAppRefreshTaskRequest(identifier: episodePushTaskIdentifier)
        request.earliestBeginDate = Date(timeIntervalSinceNow: 3 * 60 * 60)
        try? BGTaskScheduler.shared.submit(request)
    }
}
