import Foundation

enum UserRole: String, Codable, CaseIterable, Identifiable {
    case customer = "CUSTOMER"
    case barber = "BARBER"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .customer: return "Customer"
        case .barber: return "Barber / Salon Owner"
        }
    }
}

enum OtpChannel: String, Codable, CaseIterable, Identifiable {
    case email = "email"
    case phone = "phone"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .email: return "Email OTP"
        case .phone: return "Phone OTP"
        }
    }
}

struct UserAccount: Codable, Identifiable, Equatable {
    let id: UUID
    var fullName: String
    var email: String
    var phone: String
    var passwordHash: String
    var role: UserRole
    var location: String
    var preferredFrequencyDays: Int
    var preferredSalonId: UUID?
    var createdAt: Date
}

struct Salon: Codable, Identifiable, Equatable {
    let id: UUID
    var ownerUserId: UUID
    var name: String
    var address: String
    var openingHours: String
    var isWhatsAppConnected: Bool
    var whatsappDisplayNumber: String
}

struct ServiceItem: Codable, Identifiable, Equatable {
    let id: UUID
    var salonId: UUID
    var name: String
    var priceInr: Int
    var durationMinutes: Int
}

enum AppointmentStatus: String, Codable {
    case pending = "PENDING"
    case confirmed = "CONFIRMED"
    case completed = "COMPLETED"
    case cancelled = "CANCELLED"
}

struct Appointment: Codable, Identifiable, Equatable {
    let id: UUID
    var salonId: UUID
    var salonName: String
    var customerUserId: UUID?
    var customerName: String
    var customerPhone: String
    var serviceName: String
    var priceInr: Int
    var scheduledDate: Date
    var status: AppointmentStatus
}

struct CustomerRecord: Codable, Identifiable, Equatable {
    let id: UUID
    var salonId: UUID
    var name: String
    var phone: String
    var frequencyDays: Int
    var lastVisitDate: Date?
    var loyaltyPoints: Int
    var notes: String

    var nextDueDate: Date? {
        guard let last = lastVisitDate else { return nil }
        return Calendar.current.date(byAdding: .day, value: frequencyDays, to: last)
    }
}

struct HaircutHistoryRecord: Codable, Identifiable, Equatable {
    let id: UUID
    var customerUserId: UUID
    var salonName: String
    var serviceName: String
    var priceInr: Int
    var haircutDate: Date
    var nextRecommendedDate: Date
}

struct WhatsAppConsent: Codable, Equatable {
    var haircutReminders: Bool = false
    var appointmentUpdates: Bool = false
    var promotionalOffers: Bool = false
    var birthdayFestival: Bool = false
    var birthdayDayMonth: String = ""
    var unsubscribedAll: Bool = false
}

struct TrimTrackPersistedState: Codable {
    var users: [UserAccount] = []
    var salons: [Salon] = []
    var services: [ServiceItem] = []
    var appointments: [Appointment] = []
    var customers: [CustomerRecord] = []
    var history: [HaircutHistoryRecord] = []
    var consentsByPhone: [String: WhatsAppConsent] = [:]
}
