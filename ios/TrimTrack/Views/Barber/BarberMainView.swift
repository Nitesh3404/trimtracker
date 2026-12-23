import SwiftUI

struct BarberMainView: View {
    @EnvironmentObject private var store: AppStore
    @State private var showAddCustomer = false
    @State private var showAddService = false
    @State private var showPrivacy = false
    @State private var showDeleteAlert = false

    var body: some View {
        let salon = store.currentSalon
        let salonAppts = store.data.appointments.filter { $0.salonId == salon?.id }
        let salonCustomers = store.data.customers.filter { $0.salonId == salon?.id }
        let salonServices = store.data.services.filter { $0.salonId == salon?.id }

        TabView {
            // Dashboard
            NavigationStack {
                List {
                    Section("Overview") {
                        LabeledContent("Salon", value: salon?.name ?? "My Salon")
                        LabeledContent("Total Customers", value: "\(salonCustomers.count)")
                        LabeledContent("Appointments", value: "\(salonAppts.count)")
                        LabeledContent("Services", value: "\(salonServices.count)")
                        LabeledContent("WhatsApp Status", value: (salon?.isWhatsAppConnected == true) ? "Connected" : "Not Connected")
                    }
                    Section("Quick Actions") {
                        Button("Add Customer") { showAddCustomer = true }
                        Button("Add Service") { showAddService = true }
                    }
                }
                .navigationTitle("Dashboard")
            }
            .tabItem { Label("Dashboard", systemImage: "square.grid.2x2") }

            // Customers
            NavigationStack {
                List {
                    if salonCustomers.isEmpty {
                        Text("No customers yet. Add your first customer to start tracking haircut schedules.")
                            .foregroundColor(.secondary)
                    } else {
                        ForEach(salonCustomers) { c in
                            VStack(alignment: .leading, spacing: 4) {
                                Text(c.name).font(.headline)
                                Text("\(c.phone) · Every \(c.frequencyDays) days")
                                    .font(.caption).foregroundColor(.secondary)
                            }
                        }
                    }
                }
                .navigationTitle("Customers")
                .toolbar {
                    Button(action: { showAddCustomer = true }) {
                        Image(systemName: "plus")
                    }
                }
            }
            .tabItem { Label("Customers", systemImage: "person.2") }

            // Calendar / Bookings
            NavigationStack {
                List {
                    if salonAppts.isEmpty {
                        Text("No appointments scheduled yet.")
                            .foregroundColor(.secondary)
                    } else {
                        ForEach(salonAppts) { a in
                            VStack(alignment: .leading, spacing: 6) {
                                Text("\(a.customerName) · \(a.serviceName)").font(.headline)
                                Text("₹\(a.priceInr) · \(a.status.rawValue)")
                                    .font(.caption).foregroundColor(.secondary)
                                if a.status == .pending {
                                    HStack {
                                        Button("Confirm") { store.updateAppointmentStatus(a.id, status: .confirmed) }
                                            .buttonStyle(.borderedProminent)
                                        Button("Cancel") { store.updateAppointmentStatus(a.id, status: .cancelled) }
                                            .buttonStyle(.bordered)
                                    }
                                } else if a.status == .confirmed {
                                    Button("Mark Completed") { store.updateAppointmentStatus(a.id, status: .completed) }
                                        .buttonStyle(.borderedProminent)
                                }
                            }
                        }
                    }
                }
                .navigationTitle("Calendar")
            }
            .tabItem { Label("Calendar", systemImage: "calendar") }

            // Settings & Safety
            NavigationStack {
                List {
                    Section("Services (\(salonServices.count))") {
                        ForEach(salonServices) { svc in
                            LabeledContent(svc.name, value: "₹\(svc.priceInr) · \(svc.durationMinutes)m")
                        }
                        Button("Add Service") { showAddService = true }
                    }
                    Section("Preferences & Privacy") {
                        Toggle("Dark Mode", isOn: $store.isDarkMode)
                        Toggle("Right-to-Left (RTL) Layout", isOn: $store.isRtl)
                        Button("Privacy & Data Safety") { showPrivacy = true }
                    }
                    Section("Account") {
                        Button("Sign Out", role: .destructive) { store.logout() }
                        Button("Delete My Account & Salon Data", role: .destructive) { showDeleteAlert = true }
                    }
                }
                .navigationTitle("Settings")
            }
            .tabItem { Label("Profile", systemImage: "person.circle") }
        }
        .tint(TrimTrackTheme.deepForestGreen)
        .sheet(isPresented: $showAddCustomer) { AddCustomerSheet() }
        .sheet(isPresented: $showAddService) { AddServiceSheet() }
        .sheet(isPresented: $showPrivacy) { PrivacyPolicySheet() }
        .alert("Delete Account & Salon Data?", isPresented: $showDeleteAlert) {
            Button("Delete Permanently", role: .destructive) { store.deleteMyAccount() }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This permanently erases your owner account, salon, services, customers, appointments, and consent records on this device.")
        }
    }
}

private struct AddCustomerSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var phone = ""
    @State private var frequency = 30
    @State private var notes = ""

    var body: some View {
        NavigationStack {
            Form {
                TextField("Customer Name", text: $name)
                TextField("Phone Number", text: $phone).keyboardType(.phonePad)
                Picker("Cycle", selection: $frequency) {
                    ForEach([7, 15, 21, 30, 45], id: \.self) { Text("Every \($0) days").tag($0) }
                }
                TextField("Notes", text: $notes)
            }
            .navigationTitle("Add Customer")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        store.addCustomer(name: name, phone: phone, frequencyDays: frequency, notes: notes)
                        dismiss()
                    }
                }
            }
        }
    }
}

private struct AddServiceSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var price = ""
    @State private var duration = 35

    var body: some View {
        NavigationStack {
            Form {
                TextField("Service Name", text: $name)
                TextField("Price (₹)", text: $price).keyboardType(.numberPad)
                Stepper("Duration: \(duration) min", value: $duration, in: 10...180, step: 5)
            }
            .navigationTitle("Add Service")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        store.addService(name: name, priceInr: Int(price) ?? 0, durationMinutes: duration)
                        dismiss()
                    }
                }
            }
        }
    }
}
