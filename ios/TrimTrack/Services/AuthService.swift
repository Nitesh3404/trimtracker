import CommonCrypto
import Foundation
import Security

enum OtpRequestResult {
    case sent(expiresInSeconds: Int, resendAfterSeconds: Int)
    case notConfigured(String)
    case failed(String)
}

enum OtpVerifyResult {
    case verified(channel: OtpChannel, identifier: String, customToken: String)
    case notConfigured(String)
    case failed(String)
}

/// Blocks HTTP redirects so HTTPS tokens and credentials cannot be redirected to unintended hosts.
private final class NoRedirectSessionDelegate: NSObject, URLSessionTaskDelegate {
    func urlSession(
        _ session: URLSession,
        task: URLSessionTask,
        willPerformHTTPRedirection response: HTTPURLResponse,
        newRequest request: URLRequest,
        completionHandler: @escaping (URLRequest?) -> Void
    ) {
        completionHandler(nil)
    }
}

/// Secure password hashing (salted PBKDF2-HMAC-SHA256) and HTTPS-only Email/Phone OTP client.
enum AuthService {
    private static let notConfiguredMessage =
        "OTP verification is not active yet. Please sign in with your Password using your email or mobile number."

    private static let session: URLSession = {
        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 15
        config.timeoutIntervalForResource = 20
        config.waitsForConnectivity = false
        return URLSession(configuration: config, delegate: NoRedirectSessionDelegate(), delegateQueue: nil)
    }()

    static var configuredBaseUrl: String {
        let raw = (Bundle.main.object(forInfoDictionaryKey: "OTP_BACKEND_BASE_URL") as? String ?? "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        return raw
    }

    static var isOtpConfigured: Bool {
        isSafePublicHttpsUrl(configuredBaseUrl)
    }

    static func isValidEmail(_ email: String) -> Bool {
        let trimmed = email.trimmingCharacters(in: .whitespacesAndNewlines)
        let pattern = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        return trimmed.range(of: pattern, options: .regularExpression) != nil
    }

    static func normalizePhoneDigits(_ raw: String) -> String {
        raw.filter(\.isNumber)
    }

    static func isSafePublicHttpsUrl(_ rawUrl: String) -> Bool {
        guard let components = URLComponents(string: rawUrl),
              components.scheme?.lowercased() == "https",
              let host = components.host?.lowercased(), !host.isEmpty else {
            return false
        }
        if host == "localhost" || host == "127.0.0.1" || host == "::1" || host.hasSuffix(".local") {
            return false
        }
        if host.hasPrefix("0.") || host.hasPrefix("10.") || host.hasPrefix("127.") ||
            host.hasPrefix("169.254.") || host.hasPrefix("192.168.") {
            return false
        }
        let parts = host.split(separator: ".").compactMap { Int($0) }
        if parts.count == 4 && parts.allSatisfy({ (0...255).contains($0) }) {
            if parts[0] == 172 && (16...31).contains(parts[1]) {
                return false
            }
        }
        return true
    }

    // MARK: - Salted PBKDF2-HMAC-SHA256 Hashing
    static func hashPassword(_ password: String) -> String {
        var salt = [UInt8](repeating: 0, count: 16)
        let status = SecRandomCopyBytes(kSecRandomDefault, salt.count, &salt)
        precondition(status == errSecSuccess, "CSPRNG failed")
        let iterations: UInt32 = 120_000
        let derived = pbkdf2(password: password, salt: salt, iterations: iterations)
        let saltB64 = Data(salt).base64EncodedString()
        let keyB64 = Data(derived).base64EncodedString()
        return "pbkdf2:\(iterations):\(saltB64):\(keyB64)"
    }

    static func verifyPassword(_ password: String, stored: String) -> Bool {
        let parts = stored.split(separator: ":")
        guard parts.count == 4,
              parts[0] == "pbkdf2",
              let iterations = UInt32(parts[1]),
              let saltData = Data(base64Encoded: String(parts[2])),
              let expectedData = Data(base64Encoded: String(parts[3])) else {
            return false
        }
        let actual = pbkdf2(password: password, salt: [UInt8](saltData), iterations: iterations)
        return constantTimeEqual(actual, [UInt8](expectedData))
    }

    private static func pbkdf2(password: String, salt: [UInt8], iterations: UInt32) -> [UInt8] {
        var derived = [UInt8](repeating: 0, count: 32)
        let passwordBytes = Array(password.utf8)
        CCKeyDerivationPBKDF(
            CCPBKDFAlgorithm(kCCPBKDF2),
            password,
            passwordBytes.count,
            salt,
            salt.count,
            CCPseudoRandomAlgorithm(kCCPRFHmacAlgSHA256),
            iterations,
            &derived,
            derived.count
        )
        return derived
    }

    private static func constantTimeEqual(_ lhs: [UInt8], _ rhs: [UInt8]) -> Bool {
        guard lhs.count == rhs.count else { return false }
        var diff: UInt8 = 0
        for i in 0..<lhs.count {
            diff |= lhs[i] ^ rhs[i]
        }
        return diff == 0
    }

    // MARK: - Live Server-Side OTP API
    static func requestOtp(channel: OtpChannel, identifier: String) async -> OtpRequestResult {
        let base = configuredBaseUrl
        guard isSafePublicHttpsUrl(base),
              let url = URL(string: "\(base)/requestAuthOtp") else {
            return .notConfigured(notConfiguredMessage)
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: [
            "channel": channel.rawValue,
            "identifier": identifier.trimmingCharacters(in: .whitespacesAndNewlines)
        ])
        do {
            let (data, response) = try await session.data(for: request)
            guard let http = response as? HTTPURLResponse else {
                return .failed("Unexpected server response.")
            }
            let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
            if (200...299).contains(http.statusCode) {
                return .sent(
                    expiresInSeconds: json?["expiresInSeconds"] as? Int ?? 300,
                    resendAfterSeconds: json?["resendAfterSeconds"] as? Int ?? 60
                )
            }
            let msg = (json?["error"] as? String) ?? "Could not send verification code."
            return .failed(msg)
        } catch {
            return .failed("Unable to reach OTP service. Check your connection.")
        }
    }

    static func verifyOtp(channel: OtpChannel, identifier: String, code: String) async -> OtpVerifyResult {
        let base = configuredBaseUrl
        guard isSafePublicHttpsUrl(base),
              let url = URL(string: "\(base)/verifyAuthOtp") else {
            return .notConfigured(notConfiguredMessage)
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: [
            "channel": channel.rawValue,
            "identifier": identifier.trimmingCharacters(in: .whitespacesAndNewlines),
            "code": code.trimmingCharacters(in: .whitespacesAndNewlines)
        ])
        do {
            let (data, response) = try await session.data(for: request)
            guard let http = response as? HTTPURLResponse else {
                return .failed("Unexpected server response.")
            }
            let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
            if (200...299).contains(http.statusCode),
               (json?["verified"] as? Bool) == true,
               let token = json?["customToken"] as? String, !token.isEmpty {
                let verifiedId = (json?["identifier"] as? String) ?? identifier
                return .verified(channel: channel, identifier: verifiedId, customToken: token)
            }
            let msg = (json?["error"] as? String) ?? "Invalid or expired verification code."
            return .failed(msg)
        } catch {
            return .failed("Unable to verify code right now. Check your connection.")
        }
    }
}
