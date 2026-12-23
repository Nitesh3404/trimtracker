import Foundation
import SwiftUI

enum AuthRoute {
    case splash
    case onboarding
    case welcome
    case login
    case registerRole
    case registerBarber
    case registerCustomer
}

@MainActor
final class AppStore: ObservableObject {
    private static let sessionUserIdKey = "logged_in_user_id"
    private static let sessionTokenKey = "verified_custom_token"
    private static let darkModeKey = "is_dark_mode"
    private static let rtlKey = "is_rtl_mode"

    @Published var isReady = false
    @Published var authRoute: AuthRoute = .splash
    @Published var data = TrimTrackPersistedState()
    @Published var currentUserId: UUID?
    @Published var isLoading = false
    @Published var authError: String?
    @Published var toastMessage: String?

    // OTP state
    @Published var otpSent = false
    @Published var otpChannel: OtpChannel = .phone
    @Published var otpIdentifierPending = ""
    @Published var otpResendSeconds = 0
    @Published var verifiedEmailPrefill = ""
    @Published var verifiedPhonePrefill = ""

    // Brute-force protection
    @Published var loginLockoutSeconds = 0
    private var failedLoginAttempts = 0
    private var otpTimerTask: Task<Void, Never>?
    private var lockoutTimerTask: Task<Void, Never>?

    @Published var isDarkMode: Bool {
        didSet { UserDefaults.standard.set(isDarkMode, forKey: Self.darkModeKey) }
    }
    @Published var isRtl: Bool {
        didSet { UserDefaults.standard.set(isRtl, forKey: Self.rtlKey) }
    }

    var currentUser: UserAccount? {
        guard let id = currentUserId else { return nil }
        return data.users.first(where: { $0.id == id })
    }

    var currentSalon: Salon? {
        guard let user = currentUser else { return nil }
        return data.salons.first(where: { $0.ownerUserId == user.id })
    }

    private var storeFileURL: URL {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir.appendingPathComponent("trimtrack_store.json")
    }

    init() {
        self.isDarkMode = UserDefaults.standard.bool(forKey: Self.darkModeKey)
        self.isRtl = UserDefaults.standard.bool(forKey: Self.rtlKey)
        loadFromDisk()
        if let savedId = KeychainService.read(forKey: Self.sessionUserIdKey),
           let uuid = UUID(uuidString: savedId),
           data.users.contains(where: { $0.id == uuid }) {
            currentUserId = uuid
        } else {
            currentUserId = nil
        }
        Task {
            try? await Task.sleep(nanoseconds: 1_500_000_000)
            self.isReady = true
            if self.currentUser == nil {
                self.authRoute = .onboarding
            }
        }
    }

    // MARK: - Encrypted-at-Rest Local Persistence (iOS Complete File Protection)
    private func loadFromDisk() {
        guard let raw = try? Data(contentsOf: storeFileURL),
              let decoded = try? JSONDecoder().decode(TrimTrackPersistedState.self, from: raw) else {
            data = TrimTrackPersistedState()
            return
        }
        data = decoded
    }

    private func saveToDisk() {
        guard let encoded = try? JSONEncoder().encode(data) else { return }
        try? encoded.write(to: storeFileURL, options: [.atomic, .completeFileProtection])
    }

    // MARK: - Authentication
    func setAuthRoute(_ route: AuthRoute) {
        otpTimerTask?.cancel()
        otpSent = false
        otpResendSeconds = 0
        authError = nil
        authRoute = route
    }

    func resetOtpChallenge() {
        otpTimerTask?.cancel()
        otpSent = false
        otpResendSeconds = 0
        otpIdentifierPending = ""
        authError = nil
    }

    func loginWithEmail(email: String, password: String) {
        guard loginLockoutSeconds == 0 else {
            authError = "Too many failed attempts. Try again in \(loginLockoutSeconds)s."
            return
        }
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard AuthService.isValidEmail(cleanEmail) else {
            authError = "Enter a valid email address."
            return
        }
        guard let user = data.users.first(where: { $0.email.lowercased() == cleanEmail }),
              AuthService.verifyPassword(password, stored: user.passwordHash) else {
            failedLoginAttempts += 1
            if failedLoginAttempts >= 5 {
                startLockout(seconds: 30)
                authError = "Too many failed attempts. Sign-in paused for 30s."
            } else {
                authError = "Invalid email or password."
            }
            return
        }
        failedLoginAttempts = 0
        lockoutTimerTask?.cancel()
        loginLockoutSeconds = 0
        authError = nil
        _ = KeychainService.save(user.id.uuidString, forKey: Self.sessionUserIdKey)
        currentUserId = user.id
        toastMessage = "Welcome back, \(user.fullName)!"
    }

    func requestOtp(channel: OtpChannel, identifier: String) {
        let clean = identifier.trimmingCharacters(in: .whitespacesAndNewlines)
        let valid: Bool
        if channel == .email {
            valid = AuthService.isValidEmail(clean)
        } else {
            let digits = AuthService.normalizePhoneDigits(clean)
            valid = digits.count >= 10 && digits.count <= 15
        }
        guard valid else {
            authError = channel == .email ? "Enter a valid email address." : "Enter a valid mobile number with country code."
            return
        }
        isLoading = true
        authError = nil
        Task {
            let res = await AuthService.requestOtp(channel: channel, identifier: clean)
            isLoading = false
            switch res {
            case .sent(_, let resendAfter):
                otpSent = true
                otpChannel = channel
                otpIdentifierPending = clean
                toastMessage = channel == .email ? "6-digit code sent to your email." : "6-digit code sent via SMS."
                startOtpResendTimer(seconds: resendAfter)
            case .notConfigured(let msg), .failed(let msg):
                otpSent = false
                authError = msg
            }
        }
    }

    func verifyOtp(channel: OtpChannel, identifier: String, code: String) {
        let digits = code.filter(\.isNumber)
        guard digits.count == 6 else {
            authError = "Enter the 6-digit verification code."
            return
        }
        isLoading = true
        authError = nil
        Task {
            let res = await AuthService.verifyOtp(channel: channel, identifier: identifier, code: digits)
            isLoading = false
            switch res {
            case .verified(let ch, let verifiedId, let customToken):
                otpTimerTask?.cancel()
                otpSent = false
                otpResendSeconds = 0
                otpIdentifierPending = ""
                _ = KeychainService.save(customToken, forKey: Self.sessionTokenKey)

                let matchedUser: UserAccount?
                if ch == .email {
                    matchedUser = data.users.first(where: { $0.email.lowercased() == verifiedId.lowercased() })
                } else {
                    let targetDigits = AuthService.normalizePhoneDigits(verifiedId).suffix(10)
                    matchedUser = data.users.first(where: {
                        AuthService.normalizePhoneDigits($0.phone).suffix(10) == targetDigits
                    })
                }
                if let user = matchedUser {
                    _ = KeychainService.save(user.id.uuidString, forKey: Self.sessionUserIdKey)
                    currentUserId = user.id
                    toastMessage = "Verified! Welcome back, \(user.fullName)."
                } else {
                    if ch == .email {
                        verifiedEmailPrefill = verifiedId
                    } else {
                        verifiedPhonePrefill = String(AuthService.normalizePhoneDigits(verifiedId).suffix(10))
                    }
                    authRoute = .registerRole
                    toastMessage = "Verified! Choose your role to finish creating your account."
                }
            case .notConfigured(let msg), .failed(let msg):
                authError = msg
            }
        }
    }

    func registerCustomer(
        fullName: String,
        phone: String,
        email: String,
        password: String,
        location: String,
        frequencyDays: Int
    ) {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let cleanPhone = AuthService.normalizePhoneDigits(phone)
        guard !fullName.trimmingCharacters(in: .whitespaces).isEmpty,
              cleanPhone.count >= 10,
              AuthService.isValidEmail(cleanEmail),
              password.count >= 8 else {
            authError = "Enter your name, 10-digit phone, valid email, and a password of at least 8 characters."
            return
        }
        guard !data.users.contains(where: { $0.email.lowercased() == cleanEmail }) else {
            authError = "Email is already registered."
            return
        }
        guard !data.users.contains(where: { AuthService.normalizePhoneDigits($0.phone) == cleanPhone }) else {
            authError = "Mobile number is already registered."
            return
        }
        let user = UserAccount(
            id: UUID(),
            fullName: fullName.trimmingCharacters(in: .whitespaces),
            email: cleanEmail,
            phone: cleanPhone,
            passwordHash: AuthService.hashPassword(password),
            role: .customer,
            location: location.trimmingCharacters(in: .whitespaces),
            preferredFrequencyDays: frequencyDays,
            preferredSalonId: nil,
            createdAt: Date()
        )
        data.users.append(user)
        saveToDisk()
        _ = KeychainService.save(user.id.uuidString, forKey: Self.sessionUserIdKey)
        currentUserId = user.id
        authError = nil
        toastMessage = "Account created!"
    }

    func registerBarber(
        fullName: String,
        salonName: String,
        phone: String,
        email: String,
        password: String,
        address: String,
        openingHours: String,
        starterService: String,
        starterPrice: Int
    ) {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let cleanPhone = AuthService.normalizePhoneDigits(phone)
        guard !fullName.trimmingCharacters(in: .whitespaces).isEmpty,
              !salonName.trimmingCharacters(in: .whitespaces).isEmpty,
              cleanPhone.count >= 10,
              AuthService.isValidEmail(cleanEmail),
              password.count >= 8 else {
            authError = "Enter owner name, salon name, 10-digit phone, valid email, and a password of at least 8 characters."
            return
        }
        guard !data.users.contains(where: { $0.email.lowercased() == cleanEmail }) else {
            authError = "Email is already registered."
            return
        }
        let user = UserAccount(
            id: UUID(),
            fullName: fullName.trimmingCharacters(in: .whitespaces),
            email: cleanEmail,
            phone: cleanPhone,
            passwordHash: AuthService.hashPassword(password),
            role: .barber,
            location: address.trimmingCharacters(in: .whitespaces),
            preferredFrequencyDays: 30,
            preferredSalonId: nil,
            createdAt: Date()
        )
        let salon = Salon(
            id: UUID(),
            ownerUserId: user.id,
            name: salonName.trimmingCharacters(in: .whitespaces),
            address: address.trimmingCharacters(in: .whitespaces),
            openingHours: openingHours.trimmingCharacters(in: .whitespaces),
            isWhatsAppConnected: false,
            whatsappDisplayNumber: ""
        )
        data.users.append(user)
        data.salons.append(salon)
        if !starterService.trimmingCharacters(in: .whitespaces).isEmpty && starterPrice > 0 {
            data.services.append(ServiceItem(
                id: UUID(),
                salonId: salon.id,
                name: starterService.trimmingCharacters(in: .whitespaces),
                priceInr: starterPrice,
                durationMinutes: 35
            ))
        }
        saveToDisk()
        _ = KeychainService.save(user.id.uuidString, forKey: Self.sessionUserIdKey)
        currentUserId = user.id
        authError = nil
        toastMessage = "Salon '\(salon.name)' launched on TrimTrack!"
    }

    func logout() {
        KeychainService.delete(forKey: Self.sessionUserIdKey)
        KeychainService.delete(forKey: Self.sessionTokenKey)
        currentUserId = nil
        otpTimerTask?.cancel()
        otpSent = false
        otpResendSeconds = 0
        authError = nil
        authRoute = .welcome
        toastMessage = "Signed out securely."
    }

    func deleteMyAccount() {
        guard let user = currentUser else { return }
        let ownedSalonIds = Set(data.salons.filter { $0.ownerUserId == user.id }.map(\.id))
        data.users.removeAll { $0.id == user.id }
        data.salons.removeAll { ownedSalonIds.contains($0.id) }
        data.services.removeAll { ownedSalonIds.contains($0.salonId) }
        data.customers.removeAll { ownedSalonIds.contains($0.salonId) }
        data.appointments.removeAll { ownedSalonIds.contains($0.salonId) || $0.customerUserId == user.id || $0.customerPhone == user.phone }
        data.history.removeAll { $0.customerUserId == user.id }
        data.consentsByPhone.removeValue(forKey: user.phone)
        saveToDisk()
        logout()
        toastMessage = "Your account and all personal data have been permanently deleted."
    }

    // MARK: - Domain Operations
    func addCustomer(name: String, phone: String, frequencyDays: Int, notes: String) {
        guard let salon = currentSalon else { return }
        let cleanPhone = AuthService.normalizePhoneDigits(phone)
        guard !name.trimmingCharacters(in: .whitespaces).isEmpty, cleanPhone.count >= 10 else { return }
        data.customers.append(CustomerRecord(
            id: UUID(),
            salonId: salon.id,
            name: name.trimmingCharacters(in: .whitespaces),
            phone: cleanPhone,
            frequencyDays: frequencyDays,
            lastVisitDate: nil,
            loyaltyPoints: 0,
            notes: notes.trimmingCharacters(in: .whitespaces)
        ))
        saveToDisk()
    }

    func addService(name: String, priceInr: Int, durationMinutes: Int) {
        guard let salon = currentSalon, !name.trimmingCharacters(in: .whitespaces).isEmpty, priceInr > 0 else { return }
        data.services.append(ServiceItem(
            id: UUID(),
            salonId: salon.id,
            name: name.trimmingCharacters(in: .whitespaces),
            priceInr: priceInr,
            durationMinutes: durationMinutes
        ))
        saveToDisk()
    }

    func bookAppointment(salon: Salon, service: ServiceItem, date: Date) {
        guard let user = currentUser else { return }
        data.appointments.append(Appointment(
            id: UUID(),
            salonId: salon.id,
            salonName: salon.name,
            customerUserId: user.id,
            customerName: user.fullName,
            customerPhone: user.phone,
            serviceName: service.name,
            priceInr: service.priceInr,
            scheduledDate: date,
            status: .pending
        ))
        saveToDisk()
        toastMessage = "Booking request sent to \(salon.name)."
    }

    func updateAppointmentStatus(_ id: UUID, status: AppointmentStatus) {
        guard let idx = data.appointments.firstIndex(where: { $0.id == id }) else { return }
        data.appointments[idx].status = status
        if status == .completed {
            let appt = data.appointments[idx]
            if let custId = appt.customerUserId {
                let freq = data.users.first(where: { $0.id == custId })?.preferredFrequencyDays ?? 30
                let nextDate = Calendar.current.date(byAdding: .day, value: freq, to: Date()) ?? Date()
                data.history.append(HaircutHistoryRecord(
                    id: UUID(),
                    customerUserId: custId,
                    salonName: appt.salonName,
                    serviceName: appt.serviceName,
                    priceInr: appt.priceInr,
                    haircutDate: Date(),
                    nextRecommendedDate: nextDate
                ))
            }
        }
        saveToDisk()
    }

    func consent(for phone: String) -> WhatsAppConsent {
        data.consentsByPhone[phone] ?? WhatsAppConsent()
    }

    func updateConsent(for phone: String, _ consent: WhatsAppConsent) {
        data.consentsByPhone[phone] = consent
        saveToDisk()
    }

    func optOutAll(for phone: String) {
        var c = consent(for: phone)
        c.haircutReminders = false
        c.appointmentUpdates = false
        c.promotionalOffers = false
        c.birthdayFestival = false
        c.unsubscribedAll = true
        updateConsent(for: phone, c)
        toastMessage = "Unsubscribed from all WhatsApp messages."
    }

    private func startOtpResendTimer(seconds: Int) {
        otpTimerTask?.cancel()
        otpResendSeconds = max(seconds, 1)
        otpTimerTask = Task {
            while otpResendSeconds > 0 && !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                if !Task.isCancelled {
                    otpResendSeconds -= 1
                }
            }
        }
    }

    private func startLockout(seconds: Int) {
        lockoutTimerTask?.cancel()
        loginLockoutSeconds = seconds
        lockoutTimerTask = Task {
            while loginLockoutSeconds > 0 && !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                if !Task.isCancelled {
                    loginLockoutSeconds -= 1
                }
            }
            if !Task.isCancelled {
                failedLoginAttempts = 0
                authError = nil
            }
        }
    }
}
