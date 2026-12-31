import SwiftUI

/// Révèle le premier joueur, déjà tiré par le store à la création de la partie.
struct FirstPlayerDrawView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var angle = 0.0
    @State private var settled = false

    private let size: Double = 300

    var body: some View {
        if let game = store.game,
           let winnerIndex = game.players.firstIndex(where: { $0.id == game.firstPlayerId }) {
            let winner = game.players[winnerIndex]
            let step = 360 / Double(game.players.count)

            VStack(spacing: 32) {
                SectionLabel(settled ? "commence la partie" : "qui commence ?")

                ZStack {
                    Circle()
                        .fill(.clear)
                        .frame(width: size * 0.78, height: size * 0.78)
                        .glassEffect(.clear, in: .circle)

                    needle

                    ForEach(Array(game.players.enumerated()), id: \.element.id) { index, player in
                        disc(player, degrees: Double(index) * step, isWinner: settled && index == winnerIndex)
                    }
                }
                .frame(width: size, height: size)

                Text(settled ? winner.name : "touche pour arrêter le tirage")
                    .font(settled ? .system(size: 44, weight: .semibold, design: .serif) : .footnote)
                    .foregroundStyle(settled ? Theme.color(of: winner) : Theme.creamDim)
                    .frame(height: 60)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(.rect)
            .onTapGesture {
                if settled { store.finishDrawing() } else { settle() }
            }
            .accessibilityAddTraits(.isButton)
            .task {
                let target = 3 * 360 + Double(winnerIndex) * step
                if reduceMotion {
                    angle = target
                } else {
                    withAnimation(.timingCurve(0.16, 1, 0.3, 1, duration: 2.2)) { angle = target }
                    try? await Task.sleep(for: .seconds(2.2))
                }
                guard !Task.isCancelled, !settled else { return }
                settle()
            }
            .task(id: settled) {
                guard settled else { return }
                try? await Task.sleep(for: .seconds(1.4))
                if !Task.isCancelled { store.finishDrawing() }
            }
        }
    }

    private var needle: some View {
        Capsule()
            .fill(LinearGradient(
                colors: [Theme.brassBright, Theme.brass.opacity(0)],
                startPoint: .top,
                endPoint: .bottom
            ))
            .frame(width: 4, height: size * 0.36)
            .offset(y: -size * 0.18)
            .rotationEffect(.degrees(angle))
            .opacity(settled ? 0.35 : 1)
    }

    private func disc(_ player: Player, degrees: Double, isWinner: Bool) -> some View {
        let radians = (degrees - 90) * .pi / 180

        return Text(player.emoji)
            .font(.system(size: 28))
            .frame(width: 56, height: 56)
            .background(Theme.felt800, in: .circle)
            .overlay(Circle().stroke(isWinner ? Theme.color(of: player) : Theme.felt600, lineWidth: 2))
            .scaleEffect(isWinner ? 1.32 : 1)
            .opacity(settled && !isWinner ? 0.26 : 1)
            .offset(x: size * 0.41 * cos(radians), y: size * 0.41 * sin(radians))
    }

    private func settle() {
        withAnimation(.bouncy) { settled = true }
        Haptics.play(.validate, store.settings)
    }
}
