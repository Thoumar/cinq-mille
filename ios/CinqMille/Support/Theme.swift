import SwiftUI

/// « Feutre de table » : les teintes de app/globals.css et lib/colors.ts.
enum Theme {
    static let felt950 = Color(hex: 0x06170F)
    static let felt900 = Color(hex: 0x0A2317)
    static let felt800 = Color(hex: 0x0F2E1F)
    static let felt600 = Color(hex: 0x1A4832)
    static let paper = Color(hex: 0xF1EAD7)
    static let paperLine = Color(hex: 0xD3C8AC)
    static let ink = Color(hex: 0x221D15)
    static let inkSoft = Color(hex: 0x6B6151)
    static let cream = Color(hex: 0xF2EEE2)
    static let creamDim = Color(hex: 0xA3BBAC)
    static let brass = Color(hex: 0xD9A441)
    static let brassBright = Color(hex: 0xF0C76A)
    static let brick = Color(hex: 0xEA7A6D)

    private static let players: [Color] = [
        0xE8B44A, 0x6FC3E8, 0x74D69A, 0xF08A7A, 0xB39AE0, 0xF2D06B, 0xEA8FB4, 0x4FBFAE,
    ].map { Color(hex: $0) }

    static func color(of player: Player) -> Color {
        players[player.colorIndex % players.count]
    }

    static let emojis = [
        "🐻", "🦊", "🐸", "🦉", "🦁", "🐧", "🐙", "🦄",
        "🐳", "🦖", "🐝", "🦩", "🐺", "🦔", "🐨", "🐼",
        "🦝", "🐢", "🦑", "🦒", "🐡", "🦋", "🐌", "🦜",
    ]
}

extension Color {
    init(hex: UInt32) {
        self.init(
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255
        )
    }
}

extension Int {
    /// « 4 900 », avec l'espace française des milliers.
    var points: String {
        formatted(.number.locale(Locale(identifier: "fr_FR")))
    }

    func counted(_ singular: String) -> String {
        "\(self) \(singular)\(self > 1 ? "s" : "")"
    }
}

extension TimeInterval {
    var gameDuration: String {
        let minutes = Int((self / 60).rounded())
        if minutes < 60 { return "\(minutes) min" }
        return "\(minutes / 60) h \(String(format: "%02d", minutes % 60))"
    }
}

/// Le fond de toute l'application. Les halos donnent au verre de la matière à réfracter.
struct FeltBackground: View {
    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Theme.felt600, Theme.felt900, Theme.felt950],
                startPoint: .top,
                endPoint: .bottom
            )
            RadialGradient(
                colors: [Theme.brass.opacity(0.28), .clear],
                center: .init(x: 0.85, y: 0.12),
                startRadius: 0,
                endRadius: 320
            )
            RadialGradient(
                colors: [Color(hex: 0x4FBFAE).opacity(0.22), .clear],
                center: .init(x: 0.1, y: 0.85),
                startRadius: 0,
                endRadius: 360
            )
        }
        .ignoresSafeArea()
    }
}

struct SectionLabel: View {
    let text: String

    init(_ text: String) {
        self.text = text
    }

    var body: some View {
        Text(text.uppercased())
            .font(.caption2.weight(.bold))
            .tracking(1.6)
            .foregroundStyle(Theme.creamDim)
    }
}

/// L'action principale d'un écran, en verre teinté de laiton.
struct PrimaryButton: View {
    let title: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.headline.weight(.black))
                .foregroundStyle(Theme.felt950)
                .frame(maxWidth: .infinity, minHeight: 44)
        }
        .buttonStyle(.glassProminent)
        .buttonBorderShape(.capsule)
        .controlSize(.large)
        .tint(Theme.brass)
    }
}
