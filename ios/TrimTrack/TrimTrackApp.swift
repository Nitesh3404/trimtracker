import SwiftUI

@main
struct TrimTrackApp: App {
    @StateObject private var store = AppStore()

    var body: some Scene {
        WindowGroup {
            Group {
                if !store.isReady || store.currentUser == nil {
                    AuthFlowView()
                } else if store.currentUser?.role == .barber {
                    BarberMainView()
                } else {
                    CustomerMainView()
                }
            }
            .environmentObject(store)
            .preferredColorScheme(store.isDarkMode ? .dark : .light)
            .environment(\.layoutDirection, store.isRtl ? .rightToLeft : .leftToRight)
            .alert(
                "TrimTrack",
                isPresented: Binding(
                    get: { store.toastMessage != nil },
                    set: { if !$0 { store.toastMessage = nil } }
                )
            ) {
                Button("OK", role: .cancel) { store.toastMessage = nil }
            } message: {
                Text(store.toastMessage ?? "")
            }
        }
    }
}
