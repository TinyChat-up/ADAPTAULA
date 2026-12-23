import SwiftUI

extension Color {
    init(hex: UInt32) {
        self.init(red: Double(hex >> 16 & 0xFF) / 255, green: Double(hex >> 8 & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }

    static let ink = Color(hex: 0x080808)
    static let soft = Color(hex: 0x3D3D42)
    static let paper = Color(hex: 0xFBF7EE)
    static let teal = Color(hex: 0x9CD3D0)
    static let coral = Color(hex: 0xF59D8F)
    static let lilac = Color(hex: 0xC5B4EA)
    static let sky = Color(hex: 0xA9CDF2)
    static let sun = Color(hex: 0xFFE07A)
}

extension Support {
    var color: Color {
        switch self {
        case .dyslexia: .teal
        case .adhd: .coral
        case .autism: .lilac
        case .easyRead: .sun
        case .language: .sky
        }
    }
}

struct PastelBackground: View {
    var body: some View {
        GeometryReader { proxy in
            let size = proxy.size
            ZStack {
                Color.white
                blob(Color(hex: 0xC4EFEA), size.width * 0.95).position(x: 0, y: size.height * 0.14)
                blob(Color(hex: 0xDDD3F7), size.width * 0.95).position(x: size.width, y: size.height * 0.34)
                blob(Color(hex: 0xFFE6DA), size.width * 0.95).position(x: size.width * 0.4, y: size.height * 0.78)
            }
        }
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }

    private func blob(_ color: Color, _ radius: CGFloat) -> some View {
        RadialGradient(colors: [color, color.opacity(0)], center: .center, startRadius: 0, endRadius: radius)
            .frame(width: radius * 2, height: radius * 2)
    }
}

/// Título con una parte marcada, como con un rotulador.
struct MarkedTitle: View {
    var before = ""
    var marked: String
    var after = ""
    var color: Color

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 0) {
            Text(before)
            Text(marked)
                .padding(.horizontal, 4)
                .background(alignment: .bottom) { color.frame(height: 15).padding(.bottom, 4) }
            Text(after)
        }
        .font(.system(.largeTitle, weight: .heavy))
        .tracking(-1)
        .lineLimit(1)
        .minimumScaleFactor(0.5)
        .foregroundStyle(Color.ink)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isHeader)
    }
}

struct PrimaryButton: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .frame(maxWidth: .infinity, minHeight: 56)
            .foregroundStyle(.white)
            .background(Color.ink.opacity(isEnabled ? (configuration.isPressed ? 0.75 : 1) : 0.35), in: .rect(cornerRadius: 14))
    }
}

struct SecondaryButton: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.callout.weight(.semibold))
            .frame(maxWidth: .infinity, minHeight: 50)
            .foregroundStyle(Color.ink)
            .background(.white.opacity(configuration.isPressed ? 0.6 : 1), in: .rect(cornerRadius: 14))
            .overlay { RoundedRectangle(cornerRadius: 14).stroke(Color.ink, lineWidth: 1.5) }
    }
}

struct ChipButton: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.subheadline.weight(.semibold))
            .padding(.horizontal, 14)
            .frame(minHeight: 44)
            .foregroundStyle(Color.ink)
            .background(configuration.isPressed ? Color.lilac : Color(hex: 0xF1ECFD), in: .capsule)
    }
}
