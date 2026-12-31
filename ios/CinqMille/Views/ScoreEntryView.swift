import SwiftUI

/// Saisie du tour, avec l'aperçu du résultat avant validation.
struct ScoreEntryView: View {
    @Environment(GameStore.self) private var store
    @State private var buffer = ""

    let state: PlayerState
    let onSubmit: (Int) -> Void

    private let shortcuts = [50, 100, 500, 1000]
    private let keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0"]
    private let columns = Array(repeating: GridItem(.flexible(), spacing: 10), count: 3)

    private var value: Int { Int(buffer) ?? 0 }
    private var rejection: String? { buffer.isEmpty ? nil : Rules.rejection(for: value) }

    var body: some View {
        VStack(spacing: 14) {
            VStack(spacing: 4) {
                SectionLabel("Score du tour")
                Text("\(state.player.emoji) \(state.player.name) · \(state.total.points) pts")
                    .font(.headline.monospacedDigit())
            }
            .padding(.top, 28)

            Spacer(minLength: 0)

            Text(value.points)
                .font(.system(size: 68, weight: .black).monospacedDigit())
                .opacity(buffer.isEmpty ? 0.3 : 1)
                .contentTransition(.numericText(value: Double(value)))
                .animation(.snappy, value: value)

            preview
                .font(.footnote.weight(.semibold))
                .multilineTextAlignment(.center)
                .frame(minHeight: 36)

            Spacer(minLength: 0)

            keypad
            actions
        }
        .foregroundStyle(Theme.cream)
        .padding(.horizontal, 20)
        .padding(.bottom, 12)
    }

    private var keypad: some View {
        GlassEffectContainer(spacing: 10) {
            VStack(spacing: 10) {
                HStack(spacing: 10) {
                    ForEach(shortcuts, id: \.self) { amount in
                        key("+\(amount)", font: .subheadline.weight(.bold), height: 44) {
                            update(to: String(value + amount))
                        }
                    }
                }
                LazyVGrid(columns: columns, spacing: 10) {
                    ForEach(keys, id: \.self) { digit in
                        key(digit) { update(to: buffer + digit) }
                    }
                    key("⌫") { buffer = String(buffer.dropLast()) }
                        .accessibilityLabel("Effacer un chiffre")
                }
            }
        }
    }

    private var actions: some View {
        HStack(spacing: 12) {
            Button { onSubmit(0) } label: {
                Text("Raté")
                    .font(.headline)
                    .foregroundStyle(Theme.brick)
                    .frame(maxWidth: 100, minHeight: 44)
            }
            .buttonStyle(.glass)
            .buttonBorderShape(.capsule)
            .controlSize(.large)

            PrimaryButton(title: "Valider") { onSubmit(value) }
                .disabled(buffer.isEmpty || rejection != nil)
        }
    }

    private func key(
        _ label: String,
        font: Font = .title2.weight(.bold),
        height: CGFloat = 56,
        action: @escaping () -> Void
    ) -> some View {
        Button {
            Haptics.play(.tap, store.settings)
            action()
        } label: {
            Text(label)
                .font(font.monospacedDigit())
                .frame(maxWidth: .infinity, minHeight: height)
                .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .glassEffect(.regular.interactive(), in: .rect(cornerRadius: 20))
    }

    private func update(to next: String) {
        guard let number = Int(next), number <= Rules.maxScoreInput else { return }
        buffer = String(number)
    }

    @ViewBuilder
    private var preview: some View {
        let outcome = Engine.resolveTurn(total: state.total, opened: state.opened, raw: value)

        if buffer.isEmpty {
            Text("multiple de 50 · ou « Raté » pour un tour à zéro").foregroundStyle(Theme.creamDim)
        } else if let rejection {
            Text(rejection).foregroundStyle(Theme.brick)
        } else {
            switch outcome.kind {
            case .win:
                Text("nouveau total \(Rules.goal.points) 🏆 victoire").foregroundStyle(Theme.brass)
            case .bounce:
                Text("nouveau total \(outcome.total.points) · rebond, surplus \((state.total + value - Rules.goal).points)")
                    .foregroundStyle(Theme.brass)
            case .noOpen:
                Text("sous les \(Rules.openingThreshold) : le compteur reste à \(state.total.points)")
                    .foregroundStyle(Theme.brick)
            case .miss:
                Text("tour à zéro · le total reste à \(state.total.points)")
            case .score:
                Text("nouveau total \(outcome.total.points)")
            }
        }
    }
}
