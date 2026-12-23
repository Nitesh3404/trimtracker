import SwiftUI

struct PrivacyPolicySheet: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                Section("Only Essential Data") {
                    Text("TrimTrack collects only the profile, salon, service, booking, and optional birthday details you choose to enter.")
                        .font(.subheadline)
                }
                Section("No Unnecessary Permissions") {
                    Text("TrimTrack never requests GPS location, contacts, camera, microphone, SMS inbox, or full photo library access.")
                        .font(.subheadline)
                }
                Section("Security & Encryption") {
                    Text("Sessions are stored in the iOS Keychain (WhenUnlockedThisDeviceOnly). Local records use iOS Complete File Protection. Passwords use salted PBKDF2-HMAC-SHA256 hashing, and OTP codes are verified exclusively over HTTPS with 5-minute expiration.")
                        .font(.subheadline)
                }
                Section("WhatsApp Messaging Consent") {
                    Text("Promotional, birthday, and festival messages are off by default until you explicitly opt in. You can change preferences or tap STOP / Opt Out anytime.")
                        .font(.subheadline)
                }
                Section("No Ads or Tracking") {
                    Text("TrimTrack contains no third-party advertising SDKs, behavioral trackers, or data brokers and never sells personal data.")
                        .font(.subheadline)
                }
                Section("Permanent Account Deletion") {
                    Text("Delete your account and all local data permanently anytime from your Profile or Settings tab.")
                        .font(.subheadline)
                }
            }
            .navigationTitle("Privacy & Data Safety")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                        .accessibilityLabel("Close privacy notice")
                }
            }
        }
    }
}
