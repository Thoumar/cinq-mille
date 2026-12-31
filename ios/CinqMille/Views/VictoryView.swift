import SwiftUI

struct VictoryView: View {
    @Environment(GameStore.self) private var store
    @State private var isShowingSheet = false

    var body: some View {
        if let game = store.game, let view = store.view, let winner = view.winner {
            let stats = Engine.stats(game)

            ScrollView {
                VStack(spacing: 24) {
                    hero(winner.player, stats)

                    ProgressChart(states: view.states)
                        .padding(18)
                        .glassEffect(.regular, in: .rect(cornerRadius: 28))

                    grid(stats, view, winner)

                    Button("Revoir le carnet") { isShowingSheet = true }
                        .buttonStyle(.glass)
                    Button("Ce n’était pas ça — annuler le dernier score") { store.undo() }
                        .font(.footnote.weight(.bold))
                        .foregroundStyle(Theme.creamDim)
                }
                .padding(16)
            }
            .foregroundStyle(Theme.cream)
            .safeAreaInset(edge: .bottom) { actions }
            .sheet(isPresented: $isShowingSheet) {
                ScoreSheetView(view: view).padding(16).padding(.top, 16)
            }
        }
    }

    private func hero(_ winner: Player, _ stats: GameStats) -> some View {
        VStack(spacing: 10) {
            Text("🏆").font(.system(size: 52))
            Text(winner.emoji).font(.system(size: 64))
            Text("\(winner.name) gagne")
                .font(.system(size: 38, weight: .semibold, design: .serif))
                .foregroundStyle(Theme.color(of: winner))
            Text("\(Rules.goal.points) pile · \(stats.rounds.counted("tour")) · \(stats.duration.gameDuration)")
                .font(.footnote.monospacedDigit())
                .foregroundStyle(Theme.creamDim)
        }
        .padding(.top, 32)
    }

    private var actions: some View {
        GlassEffectContainer(spacing: 10) {
            VStack(spacing: 10) {
                PrimaryButton(title: "Revanche · mêmes joueurs") { store.rematch() }
                Button { store.abandon() } label: {
                    Text("Nouvelle partie").frame(maxWidth: .infinity, minHeight: 36)
                }
                .buttonStyle(.glass)
                .buttonBorderShape(.capsule)
            }
        }
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
    }

    private func grid(_ stats: GameStats, _ view: GameView, _ winner: PlayerState) -> some View {
        func who(_ id: String?) -> String {
            view.state(of: id).map { "\($0.player.emoji) \($0.player.name)" } ?? "personne"
        }

        return GlassEffectContainer(spacing: 10) {
            LazyVGrid(columns: [GridItem(spacing: 10), GridItem()], spacing: 10) {
                tile("Meilleur tour", stats.bestTurn?.raw.points ?? "—", who(stats.bestTurn?.playerId))
                tile("Moyenne / tour", stats.winnerAverage?.points ?? "—", who(winner.id))
                tile("Tours ratés", "\(stats.mostMisses?.count ?? 0)", who(stats.mostMisses?.playerId))
                tile("Rebonds", "\(stats.mostBounces?.count ?? 0)", who(stats.mostBounces?.playerId))
            }
        }
    }

    private func tile(_ label: String, _ value: String, _ who: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            SectionLabel(label)
            Text(value).font(.title2.weight(.black).monospacedDigit())
            Text(who).font(.caption).foregroundStyle(Theme.creamDim).lineLimit(1)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .glassEffect(.regular, in: .rect(cornerRadius: 22))
    }
}
