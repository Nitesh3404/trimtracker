import SwiftUI

struct CustomerMainView: View {
    @EnvironmentObject private var store: AppStore
    @State private var showPrivacy = false
    @State private var showDeleteAlert = false

    var body: some View {
        let user = store.currentUser
        let myAppts = store.data.appointments.filter {
            $0.customerUserId == user?.id || $0.customerPhone == user?.phone
        }
        let myHistory = store.data.history.filter { $0.customerUserId == user?.id }

        TabView {
            // Home
            NavigationStack {
                List {
                    Section("Welcome") {
                        Text(user?.fullName ?? "Customer").font(.title3.bold())
                        Text("Preferred haircut cycle: every \(user?.preferredFrequencyDays ?? 30) days")
                            .font(.subheadline).foregroundColor(.secondary)
                    }
                    Section("Upcoming Appointments") {
                        let upcoming = myAppts.filter { $0.status == .pending || $0.status == .confirmed }
                        if upcoming.isEmpty {
                            Text("No upcoming appointments booked yet.").foregroundColor(.secondary)
                        } else {
                            ForEach(upcoming) { a in
                                VStack(alignment: .leading, spacing: 4) {
                                    Text("\(a.salonName) · \(a.serviceName)").font(.headline)
                                    Text("₹\(a.priceInr) · \(a.status.rawValue)").font(.caption).foregroundColor(.secondary)
                                }
                            }
                        }
                    }
                }
                .navigationTitle("TrimTrack")
            }
            .tabItem { Label("Home", systemImage: "house") }

            // Explore Salons
            NavigationStack {
                List {
                    if store.data.salons.isEmpty {
                        Text("No salons registered on this device yet. Salon owners can register to appear here.")
                            .foregroundColor(.secondary)
                    } else {
                        ForEach(store.data.salons) { salon in
                            let svcs = store.data.services.filter { $0.salonId == salon.id }
                            Section(salon.name) {
                                if !salon.address.isEmpty {
                                    Text(salon.address).font(.caption).foregroundColor(.secondary)
                                }
                                ForEach(svcs) { svc in
                                    HStack {
                                        VStack(alignment: .leading) {
                                            Text(svc.name).font(.headline)
                                            Text("\(svc.durationMinutes) min · ₹\(svc.priceInr)").font(.caption).foregroundColor(.secondary)
                                        }
                                        Spacer()
                                        Button("Book") {
                                            store.bookAppointment(salon: salon, service: svc, date: Date())
                                        }
                                        .buttonStyle(.borderedProminent)
                                    }
                                }
                            }
                        }
                    }
                }
                .navigationTitle("Explore")
            }
            .tabItem { Label("Explore", systemImage: "magnifyingglass") }

            // History
            NavigationStack {
                List {
                    if myHistory.isEmpty {
                        Text("Your completed haircut records will appear here.").foregroundColor(.secondary)
                    } else {
                        ForEach(myHistory) { h in
                            VStack(alignment: .leading, spacing: 4) {
                                Text("\(h.serviceName) · \(h.salonName)").font(.headline)
                                Text("₹\(h.priceInr)").font(.caption).foregroundColor(.secondary)
                            }
                        }
                    }
                }
                .navigationTitle("History")
            }
            .tabItem { Label("History", systemImage: "clock.arrow.circlepath") }

            // Profile, Consent & Safety
            NavigationStack {
                let phone = user?.phone ?? ""
                let consentBinding = Binding<WhatsAppConsent>(
                    get: { store.consent(for: phone) },
                    set: { store.updateConsent(for: phone, $0) }
                )

                List {
                    Section("Account") {
                        LabeledContent("Name", value: user?.fullName ?? "")
                        LabeledContent("Email", value: user?.email ?? "")
                        LabeledContent("Phone", value: phone)
                    }
                    Section(header: Text("WhatsApp Consent"), footer: Text("Promotional & festival messages are OFF by default.")) {
                        Toggle("Haircut Reminders", isOn: consentBinding.haircutReminders)
                        Toggle("Appointment Updates", isOn: consentBinding.appointmentUpdates)
                        Toggle("Promotional Offers", isOn: consentBinding.promotionalOffers)
                        Toggle("Birthday & Festival Messages", isOn: consentBinding.birthdayFestival)
                        Button("STOP / Opt Out All", role: .destructive) { store.optOutAll(for: phone) }
                    }
                    Section("Preferences & Privacy") {
                        Toggle("Dark Mode", isOn: $store.isDarkMode)
                        Toggle("Right-to-Left (RTL) Layout", isOn: $store.isRtl)
                        Button("Privacy & Data Safety") { showPrivacy = true }
                    }
                    Section("Security") {
                        Button("Sign Out", role: .destructive) { store.logout() }
                        Button("Delete My Account & Data", role: .destructive) { showDeleteAlert = true }
                    }
                }
                .navigationTitle("Profile")
            }
            .tabItem { Label("Profile", systemImage: "person.circle") }
        }
        .tint(TrimTrackTheme.deepForestGreen)
        .sheet(isPresented: $showPrivacy) { PrivacyPolicySheet() }
        .alert("Delete My Account & Data?", isPresented: $showDeleteAlert) {
            Button("Delete Permanently", role: .destructive) { store.deleteMyAccount() }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This permanently erases your account, bookings, haircut history, and consent records on this device.")
        }
    }
}
