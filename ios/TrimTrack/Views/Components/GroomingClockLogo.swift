import SwiftUI

struct GroomingClockLogo: View {
    var size: CGFloat = 72

    var body: some View {
        ZStack {
            Circle()
                .fill(TrimTrackTheme.deepForestGreen)
            Circle()
                .strokeBorder(TrimTrackTheme.champagneGold, lineWidth: max(size * 0.06, 2))
            ForEach(0..<12, id: \.self) { tick in
                Rectangle()
                    .fill(TrimTrackTheme.champagneLight.opacity(tick % 3 == 0 ? 0.95 : 0.45))
                    .frame(width: max(size * 0.025, 1.2), height: tick % 3 == 0 ? size * 0.11 : size * 0.06)
                    .offset(y: -size * 0.36)
                    .rotationEffect(.degrees(Double(tick) * 30))
            }
            // Clock hands reminiscent of crossed barber shears
            RoundedRectangle(cornerRadius: 2)
                .fill(TrimTrackTheme.champagneGold)
                .frame(width: max(size * 0.045, 2), height: size * 0.28)
                .offset(y: -size * 0.11)
                .rotationEffect(.degrees(-32))
            RoundedRectangle(cornerRadius: 2)
                .fill(TrimTrackTheme.warmIvory)
                .frame(width: max(size * 0.04, 1.8), height: size * 0.24)
                .offset(y: -size * 0.09)
                .rotationEffect(.degrees(38))
            Circle()
                .fill(TrimTrackTheme.champagneGold)
                .frame(width: max(size * 0.11, 5), height: max(size * 0.11, 5))
        }
        .frame(width: size, height: size)
        .accessibilityLabel("TrimTrack Grooming Clock Logo")
    }
}
