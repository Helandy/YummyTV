import Foundation
import Varioqub
import VarioqubAppMetricaAdapter
import YummyKit

/// Нативная Swift-реализация порта `IosVarioqubBridge` поверх Varioqub iOS SDK.
final class VarioqubBridgeImpl: IosVarioqubBridge {

    func initialize(
        clientId: String,
        useAppMetricaAdapter: Bool,
        throttleIntervalSeconds: Int64,
        enableLogs: Bool
    ) {
        var config = VarioqubConfig.default
        config.fetchThrottle = TimeInterval(throttleIntervalSeconds)
        config.baseURL = nil

        let adapter: AppMetricaAdapter? = useAppMetricaAdapter ? AppMetricaAdapter() : nil
        VarioqubFacade.shared.initialize(
            clientId: clientId,
            config: config,
            idProvider: adapter,
            reporter: adapter
        )
    }

    func activateConfig(onComplete: @escaping () -> Void) {
        VarioqubFacade.shared.activateConfig {
            onComplete()
        }
    }

    func fetchConfig(
        onSuccess: @escaping () -> Void,
        onError: @escaping (String) -> Void
    ) {
        VarioqubFacade.shared.fetchConfig { status in
            switch status {
            case .success, .throttled, .cached:
                onSuccess()
            case .error(let error):
                onError(String(describing: error))
            @unknown default:
                onError("Unknown Varioqub fetch status")
            }
        }
    }

    func getBoolean(key: String, defaultValue: Bool) -> Bool {
        VarioqubFacade.shared.getBool(for: VarioqubFlag(rawValue: key), defaultValue: defaultValue)
    }

    func getString(key: String, defaultValue: String) -> String {
        VarioqubFacade.shared.getString(for: VarioqubFlag(rawValue: key), defaultValue: defaultValue)
    }
}
