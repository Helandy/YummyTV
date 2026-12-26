import AppMetricaCore
import AppMetricaCrashes
import Foundation
import YummyKit

/// Нативная Swift-реализация порта `IosAppMetricaBridge` поверх AppMetrica iOS SDK.
/// Модуль `AppMetricaAdSupport` намеренно не подключается (IDFA/ATT не используются).
final class AppMetricaBridgeImpl: IosAppMetricaBridge {

    func activate(apiKey: String) {
        guard let configuration = AppMetricaConfiguration(apiKey: apiKey) else { return }
        configuration.areLogsEnabled = false
        AppMetrica.activate(with: configuration)
    }

    func reportEvent(name: String, params: [String: String]) {
        if params.isEmpty {
            AppMetrica.reportEvent(name: name, onFailure: nil)
        } else {
            AppMetrica.reportEvent(name: name, parameters: params, onFailure: nil)
        }
    }

    func reportError(identifier: String, message: String, stackTrace: String) {
        let error = AppMetricaError(
            identifier: identifier,
            message: message,
            parameters: stackTrace.isEmpty ? nil : ["stackTrace": stackTrace]
        )
        AppMetricaCrashes.crashes().report(error: error, onFailure: nil)
    }

    func sendEventsBuffer() {
        AppMetrica.sendEventsBuffer()
    }

    func requestDeviceIdHash(onResult: @escaping (String?) -> Void) {
        AppMetrica.requestStartupIdentifiers(
            for: [.deviceIDHashKey, .deviceIDKey],
            on: nil
        ) { identifiers, _ in
            let hash = identifiers?[.deviceIDHashKey] as? String
            if let hash, !hash.isEmpty {
                onResult(hash)
                return
            }
            let fallbackId = identifiers?[.deviceIDKey] as? String
            onResult(fallbackId?.isEmpty == false ? fallbackId : nil)
        }
    }
}
