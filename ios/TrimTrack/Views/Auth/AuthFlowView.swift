import SwiftUI

struct AuthFlowView: View {
    @EnvironmentObject private var store: AppStore

    var body: some View {
        switch store.authRoute {
        case .splash:
            SplashView()
        case .onboarding:
            OnboardingView()
        case .welcome:
            WelcomeView()
        case .login:
            LoginView()
        case .registerRole:
            RoleSelectView()
        case .registerBarber:
            BarberRegisterView()
        case .registerCustomer:
            CustomerRegisterView()
        }
    }
}

private struct SplashView: View {
    var body: some View {
        ZStack {
            LinearGradient(
                colors: [TrimTrackTheme.deepForestGreen, TrimTrackTheme.forestGreenDark],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()
            VStack(spacing: 18) {
                GroomingClockLogo(size: 104)
                Text("TrimTrack")
                    .font(.largeTitle.bold())
                    .foregroundColor(TrimTrackTheme.warmIvory)
                Text("Fresh Looks. Perfect Timing.")
                    .font(.subheadline.weight(.medium))
                    .foregroundColor(TrimTrackTheme.champagneGold)
            }
        }
    }
}

private struct OnboardingView: View {
    @EnvironmentObject private var store: AppStore
    @State private var page = 0

    private let pages: [(title: String, subtitle: String, icon: String)] = [
        ("Stay Fresh, Always", "Track every haircut and maintain your signature look effortlessly.", "scissors"),
        ("Your Barber, One Tap Away", "Discover salons, compare prices, and reserve slots in seconds.", "calendar"),
        ("Perfect Timing, Every Time", "Smart reminders alert you when your next cut is due—and pause once you book.", "bell.badge")
    ]

    var body: some View {
        VStack(spacing: 24) {
            HStack {
                GroomingClockLogo(size: 38)
                Spacer()
                Button("Skip") { store.setAuthRoute(.welcome) }
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(TrimTrackTheme.deepForestGreen)
                    .frame(minHeight: 44)
            }
            .padding(.horizontal)

            TabView(selection: $page) {
                ForEach(0..<pages.count, id: \.self) { index in
                    VStack(spacing: 18) {
                        Spacer()
                        Image(systemName: pages[index].icon)
                            .font(.system(size: 56))
                            .foregroundColor(TrimTrackTheme.champagneGold)
                            .padding(28)
                            .background(Circle().fill(TrimTrackTheme.deepForestGreen))
                        Text(pages[index].title)
                            .font(.title.bold())
                            .multilineTextAlignment(.center)
                        Text(pages[index].subtitle)
                            .font(.body)
                            .foregroundColor(.secondary)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 24)
                        Spacer()
                    }
                    .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .always))

            Button(page == pages.count - 1 ? "Get Started" : "Next") {
                if page == pages.count - 1 {
                    store.setAuthRoute(.welcome)
                } else {
                    withAnimation { page += 1 }
                }
            }
            .buttonStyle(PrimaryButtonStyle())
            .padding(.horizontal, 24)
            .padding(.bottom, 16)
        }
        .background(TrimTrackTheme.warmIvory.ignoresSafeArea())
    }
}

private struct WelcomeView: View {
    @EnvironmentObject private var store: AppStore
    @State private var showPrivacy = false

    var body: some View {
        VStack(spacing: 20) {
            Spacer()
            GroomingClockLogo(size: 88)
            Text("TrimTrack")
                .font(.largeTitle.bold())
                .foregroundColor(TrimTrackTheme.deepForestGreen)
            Text("Sign in is required to use TrimTrack. Personal grooming routines, smart reminders, and salon management in one calm workspace.")
                .font(.body)
                .foregroundColor(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 28)
            Spacer()

            VStack(spacing: 12) {
                Button("Get Started") { store.setAuthRoute(.registerRole) }
                    .buttonStyle(PrimaryButtonStyle())
                Button {
                    store.setAuthRoute(.login)
                } label: {
                    Text("Sign In (Email / Phone OTP)")
                        .font(.headline)
                        .foregroundColor(TrimTrackTheme.deepForestGreen)
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 52)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(TrimTrackTheme.deepForestGreen.opacity(0.35), lineWidth: 1.2)
                        )
                }
                Button {
                    showPrivacy = true
                } label: {
                    Label("Privacy & Data Safety", systemImage: "lock.shield")
                        .font(.subheadline.weight(.medium))
                        .foregroundColor(TrimTrackTheme.deepForestGreen)
                        .frame(minHeight: 44)
                }
            }
            .padding(.horizontal, 24)
            .padding(.bottom, 20)
        }
        .background(TrimTrackTheme.warmIvory.ignoresSafeArea())
        .sheet(isPresented: $showPrivacy) { PrivacyPolicySheet() }
    }
}

private struct LoginView: View {
    @EnvironmentObject private var store: AppStore
    @State private var selectedTab = 0 // 0=Email, 1=Phone & OTP
    @State private var emailUseOtp = false
    @State private var email = ""
    @State private var password = ""
    @State private var countryCode = "+91"
    @State private var phone = ""
    @State private var otpCode = ""
    @State private var showPrivacy = false

    private let countryCodes = ["+91", "+1", "+44", "+971", "+61", "+65"]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text("Sign in to TrimTrack")
                        .font(.title.bold())
                    Text("Login is required before using the app. Sign in with your email or phone number using a 6-digit OTP.")
                        .font(.subheadline)
                        .foregroundColor(.secondary)

                    Picker("Sign-in method", selection: $selectedTab) {
                        Text("Email").tag(0)
                        Text("Phone & OTP").tag(1)
                    }
                    .pickerStyle(.segmented)
                    .onChange(of: selectedTab) { _ in
                        otpCode = ""
                        store.resetOtpChallenge()
                    }

                    if let error = store.authError {
                        Text(error)
                            .font(.footnote)
                            .foregroundColor(TrimTrackTheme.statusRed)
                            .padding(12)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(TrimTrackTheme.statusRed.opacity(0.10))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }

                    if selectedTab == 0 {
                        Picker("Email option", selection: $emailUseOtp) {
                            Text("Password").tag(false)
                            Text("Email OTP").tag(true)
                        }
                        .pickerStyle(.segmented)
                        .onChange(of: emailUseOtp) { _ in
                            otpCode = ""
                            store.resetOtpChallenge()
                        }

                        TextField("Email Address", text: $email)
                            .textInputAutocapitalization(.never)
                            .keyboardType(.emailAddress)
                            .autocorrectionDisabled()
                            .padding(14)
                            .background(RoundedRectangle(cornerRadius: 12).stroke(Color.gray.opacity(0.35)))

                        if !emailUseOtp {
                            SecureField("Password", text: $password)
                                .padding(14)
                                .background(RoundedRectangle(cornerRadius: 12).stroke(Color.gray.opacity(0.35)))

                            Button(store.loginLockoutSeconds > 0 ? "Paused (\(store.loginLockoutSeconds)s)" : "Sign In") {
                                store.loginWithEmail(email: email, password: password)
                            }
                            .buttonStyle(PrimaryButtonStyle())
                            .disabled(store.isLoading || store.loginLockoutSeconds > 0)
                        } else {
                            otpNoticeBannerIfNeeded()
                            otpSection(channel: .email, identifier: email, changeLabel: "Change Email")
                        }
                    } else {
                        Picker("Country Code", selection: $countryCode) {
                            ForEach(countryCodes, id: \.self) { code in
                                Text(code).tag(code)
                            }
                        }
                        .pickerStyle(.menu)

                        TextField("Mobile Number (\(countryCode))", text: $phone)
                            .keyboardType(.phonePad)
                            .padding(14)
                            .background(RoundedRectangle(cornerRadius: 12).stroke(Color.gray.opacity(0.35)))

                        otpNoticeBannerIfNeeded()
                        otpSection(channel: .phone, identifier: "\(countryCode)\(phone)", changeLabel: "Change Number")
                    }

                    HStack {
                        Text("New to TrimTrack?")
                            .foregroundColor(.secondary)
                        Button("Create Account") { store.setAuthRoute(.registerRole) }
                            .fontWeight(.bold)
                            .foregroundColor(TrimTrackTheme.deepForestGreen)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 8)

                    Button {
                        showPrivacy = true
                    } label: {
                        Label("Privacy & Data Safety", systemImage: "lock.shield")
                            .font(.subheadline)
                            .foregroundColor(TrimTrackTheme.deepForestGreen)
                            .frame(maxWidth: .infinity, minHeight: 44)
                    }
                }
                .padding(20)
            }
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Back") { store.setAuthRoute(.welcome) }
                }
            }
            .sheet(isPresented: $showPrivacy) { PrivacyPolicySheet() }
        }
    }

    @ViewBuilder
    private func otpNoticeBannerIfNeeded() -> some View {
        if !AuthService.isOtpConfigured {
            Text("OTP delivery isn't active on this build yet. You can sign in right now with your Password.")
                .font(.caption)
                .foregroundColor(.secondary)
                .padding(10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.secondary.opacity(0.12))
                .clipShape(RoundedRectangle(cornerRadius: 10))
        }
    }

    @ViewBuilder
    private func otpSection(channel: OtpChannel, identifier: String, changeLabel: String) -> some View {
        if !store.otpSent || store.otpChannel != channel {
            Button(channel == .email ? "Send 6-Digit Email OTP" : "Send 6-Digit SMS OTP") {
                store.requestOtp(channel: channel, identifier: identifier)
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(store.isLoading)
        } else {
            Text("Enter the 6-digit code sent to \(store.otpIdentifierPending)")
                .font(.footnote)
                .foregroundColor(TrimTrackTheme.statusGreen)

            TextField("6-Digit OTP", text: $otpCode)
                .keyboardType(.numberPad)
                .onChange(of: otpCode) { val in
                    otpCode = String(val.filter(\.isNumber).prefix(6))
                }
                .padding(14)
                .background(RoundedRectangle(cornerRadius: 12).stroke(Color.gray.opacity(0.35)))

            Button("Verify & Sign In") {
                store.verifyOtp(channel: channel, identifier: store.otpIdentifierPending, code: otpCode)
            }
            .buttonStyle(PrimaryButtonStyle(background: TrimTrackTheme.statusGreen))
            .disabled(store.isLoading || otpCode.count != 6)

            HStack {
                Button(changeLabel) {
                    otpCode = ""
                    store.resetOtpChallenge()
                }
                Spacer()
                Button(store.otpResendSeconds > 0 ? "Resend in \(store.otpResendSeconds)s" : "Resend OTP") {
                    store.requestOtp(channel: channel, identifier: store.otpIdentifierPending)
                }
                .disabled(store.otpResendSeconds > 0 || store.isLoading)
            }
            .font(.footnote.weight(.semibold))
        }
    }
}

private struct RoleSelectView: View {
    @EnvironmentObject private var store: AppStore

    var body: some View {
        NavigationStack {
            VStack(spacing: 18) {
                Text("How will you use TrimTrack?")
                    .font(.title.bold())
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text("Choose your role once. Every sign-in routes straight to your dedicated dashboard.")
                    .font(.subheadline)
                    .foregroundColor(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                roleCard(title: "I am a Customer", subtitle: "Discover salons, book slots, and track your haircut schedule.", icon: "person.crop.circle") {
                    store.setAuthRoute(.registerCustomer)
                }
                roleCard(title: "I am a Barber / Owner", subtitle: "Manage customers, bookings, reminders, and WhatsApp engagement.", icon: "storefront") {
                    store.setAuthRoute(.registerBarber)
                }
                Spacer()
            }
            .padding(20)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Back") { store.setAuthRoute(.welcome) }
                }
            }
        }
    }

    private func roleCard(title: String, subtitle: String, icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: icon)
                    .font(.title2)
                    .foregroundColor(TrimTrackTheme.champagneGold)
                    .frame(width: 48, height: 48)
                    .background(TrimTrackTheme.deepForestGreen)
                    .clipShape(Circle())
                VStack(alignment: .leading, spacing: 4) {
                    Text(title).font(.headline).foregroundColor(.primary)
                    Text(subtitle).font(.subheadline).foregroundColor(.secondary)
                }
                Spacer()
                Image(systemName: "chevron.right").foregroundColor(.secondary)
            }
            .padding(16)
            .background(RoundedRectangle(cornerRadius: 18).stroke(TrimTrackTheme.champagneGold.opacity(0.45)))
        }
        .buttonStyle(.plain)
    }
}

private struct CustomerRegisterView: View {
    @EnvironmentObject private var store: AppStore
    @State private var fullName = ""
    @State private var phone = ""
    @State private var email = ""
    @State private var password = ""
    @State private var location = ""
    @State private var frequency = 30

    var body: some View {
        NavigationStack {
            Form {
                if let error = store.authError {
                    Text(error).foregroundColor(TrimTrackTheme.statusRed).font(.footnote)
                }
                Section("Account Details") {
                    TextField("Full Name *", text: $fullName)
                    TextField("Mobile Number *", text: $phone).keyboardType(.phonePad)
                    TextField("Email Address *", text: $email)
                        .textInputAutocapitalization(.never)
                        .keyboardType(.emailAddress)
                    SecureField("Password * (min 8 chars)", text: $password)
                    TextField("Area / City (Optional)", text: $location)
                }
                Section("Haircut Frequency") {
                    Picker("Every", selection: $frequency) {
                        ForEach([7, 15, 21, 30, 45], id: \.self) { d in
                            Text("\(d) days").tag(d)
                        }
                    }
                }
                Section {
                    Button("Create Account") {
                        store.registerCustomer(
                            fullName: fullName,
                            phone: phone,
                            email: email,
                            password: password,
                            location: location,
                            frequencyDays: frequency
                        )
                    }
                    .buttonStyle(PrimaryButtonStyle())
                }
            }
            .navigationTitle("Customer Sign Up")
            .onAppear {
                if email.isEmpty { email = store.verifiedEmailPrefill }
                if phone.isEmpty { phone = store.verifiedPhonePrefill }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Back") { store.setAuthRoute(.registerRole) }
                }
            }
        }
    }
}

private struct BarberRegisterView: View {
    @EnvironmentObject private var store: AppStore
    @State private var fullName = ""
    @State private var salonName = ""
    @State private var phone = ""
    @State private var email = ""
    @State private var password = ""
    @State private var address = ""
    @State private var hours = ""
    @State private var serviceName = ""
    @State private var servicePrice = ""

    var body: some View {
        NavigationStack {
            Form {
                if let error = store.authError {
                    Text(error).foregroundColor(TrimTrackTheme.statusRed).font(.footnote)
                }
                Section("Owner & Salon") {
                    TextField("Owner Full Name *", text: $fullName)
                    TextField("Salon / Barbershop Name *", text: $salonName)
                    TextField("Mobile Number *", text: $phone).keyboardType(.phonePad)
                    TextField("Email Address *", text: $email)
                        .textInputAutocapitalization(.never)
                        .keyboardType(.emailAddress)
                    SecureField("Password * (min 8 chars)", text: $password)
                    TextField("Address & Area", text: $address)
                    TextField("Opening Hours", text: $hours)
                }
                Section("Starter Service (Optional)") {
                    TextField("Service Name", text: $serviceName)
                    TextField("Price (₹)", text: $servicePrice).keyboardType(.numberPad)
                }
                Section {
                    Button("Launch My Salon") {
                        store.registerBarber(
                            fullName: fullName,
                            salonName: salonName,
                            phone: phone,
                            email: email,
                            password: password,
                            address: address,
                            openingHours: hours,
                            starterService: serviceName,
                            starterPrice: Int(servicePrice) ?? 0
                        )
                    }
                    .buttonStyle(PrimaryButtonStyle())
                }
            }
            .navigationTitle("Salon Setup")
            .onAppear {
                if email.isEmpty { email = store.verifiedEmailPrefill }
                if phone.isEmpty { phone = store.verifiedPhonePrefill }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Back") { store.setAuthRoute(.registerRole) }
                }
            }
        }
    }
}
