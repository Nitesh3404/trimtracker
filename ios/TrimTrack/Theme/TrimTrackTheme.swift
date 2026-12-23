import SwiftUI

enum TrimTrackTheme {
    // Primary Brand Colors — matched 1:1 with Android TrimTrack palette
    static let deepForestGreen = Color(red: 0x14 / 255.0, green: 0x36 / 255.0, blue: 0x2B / 255.0)
    static let forestGreenDark = Color(red: 0x0C / 255.0, green: 0x22 / 255.0, blue: 0x1B / 255.0)
    static let champagneGold = Color(red: 0xC9 / 255.0, green: 0xA4 / 255.0, blue: 0x5C / 255.0)
    static let champagneLight = Color(red: 0xE8 / 255.0, green: 0xD5 / 255.0, blue: 0xA8 / 255.0)
    static let warmIvory = Color(red: 0xF7 / 255.0, green: 0xF4 / 255.0, blue: 0xED / 255.0)
    static let sageSoft = Color(red: 0xE1 / 255.0, green: 0xEB / 255.0, blue: 0xE4 / 255.0)
    static let mutedSage = Color(red: 0xA5 / 255.0, green: 0xB8 / 255.0, blue: 0xAC / 255.0)
    static let softCharcoal = Color(red: 0x1E / 255.0, green: 0x25 / 255.0, blue: 0x22 / 255.0)

    // Semantic Status Colors
    static let statusGreen = Color(red: 0x1E / 255.0, green: 0x7A / 255.0, blue: 0x54 / 255.0)
    static let statusAmber = Color(red: 0xC7 / 255.0, green: 0x82 / 255.0, blue: 0x1C / 255.0)
    static let statusRed = Color(red: 0xB8 / 255.0, green: 0x32 / 255.0, blue: 0x32 / 255.0)

    static func background(for scheme: ColorScheme) -> Color {
        scheme == .dark ? forestGreenDark : warmIvory
    }

    static func surface(for scheme: ColorScheme) -> Color {
        scheme == .dark ? deepForestGreen : Color.white
    }

    static func primaryText(for scheme: ColorScheme) -> Color {
        scheme == .dark ? warmIvory : softCharcoal
    }

    static func secondaryText(for scheme: ColorScheme) -> Color {
        scheme == .dark ? mutedSage : Color(red: 0x5A / 255.0, green: 0x63 / 255.0, blue: 0x5E / 255.0)
    }

    static func border(for scheme: ColorScheme) -> Color {
        scheme == .dark ? champagneGold.opacity(0.28) : mutedSage.opacity(0.45)
    }
}

struct PrimaryButtonStyle: ButtonStyle {
    var background: Color = TrimTrackTheme.deepForestGreen
    var foreground: Color = TrimTrackTheme.warmIvory

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundColor(foreground)
            .frame(maxWidth: .infinity)
            .frame(minHeight: 52)
            .background(background.opacity(configuration.isPressed ? 0.85 : 1.0))
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}
