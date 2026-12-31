import SwiftUI

/// Annonce le recul, ou le retour à zéro, d'un joueur dont le score vient d'être pris.
struct KnockOverlay: View {
    let record: TurnRecord
    let view: GameView
    let suddenDeath: Bool
    let onDismiss: () -> Void

    @State private var hasFallen = false

    var body: some View {
        ZStack {
            Theme.felt950.opacity(0.6).ignoresSafeArea()

            VStack(spacing: 20) {
                Text(suddenDeath ? "MORT SUBITE" : "SCORE DÉJÀ PRIS")
                    .font(.caption.weight(.black))
                    .tracking(2.4)
                    .foregroundStyle(suddenDeath ? Theme.brick : Theme.brass)

                if let shooter = view.state(of: record.playerId) {
                    Text("\(shooter.player.emoji) \(shooter.player.name) tombe pile sur \(record.totalAfter.points)")
                }

                ForEach(record.knocked, id: \.playerId) { knock in
                    if let victim = view.state(of: knock.playerId) {
                        fall(knock, victim: victim.player)
                    }
                }

                Text("touche pour continuer").font(.caption).foregroundStyle(Theme.creamDim)
            }
            .multilineTextAlignment(.center)
            .padding(28)
            .frame(maxWidth: 360)
            .glassEffect(
                suddenDeath ? .regular.tint(Theme.brick.opacity(0.18)) : .regular,
                in: .rect(cornerRadius: 34)
            )
            .padding(24)
        }
        .contentShape(.rect)
        .onTapGesture(perform: onDismiss)
        .accessibilityAddTraits(.isModal)
        .task {
            try? await Task.sleep(for: .seconds(0.3))
            withAnimation(.smooth(duration: 0.9)) { hasFallen = true }
            try? await Task.sleep(for: .seconds(2.9))
            if !Task.isCancelled { onDismiss() }
        }
    }

    private func fall(_ knock: Knock, victim: Player) -> some View {
        VStack(spacing: 6) {
            Text("\(victim.emoji) \(victim.name) \(suddenDeath ? "repart à zéro" : "recule")")
                .font(.headline)
                .foregroundStyle(Theme.color(of: victim))
            HStack(alignment: .firstTextBaseline, spacing: 10) {
                Text(knock.from.points).strikethrough().foregroundStyle(Theme.creamDim)
                Image(systemName: "arrow.down").foregroundStyle(Theme.creamDim)
                Text((hasFallen ? knock.to : knock.from).points)
                    .font(.system(size: 44, weight: .black).monospacedDigit())
                    .foregroundStyle(Theme.brick)
                    .contentTransition(.numericText(countsDown: true))
            }
        }
    }
}
