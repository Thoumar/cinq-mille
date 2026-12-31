import SwiftUI

struct GameScreen: View {
    private enum ActiveSheet: Identifiable {
        case entry, chart, settings, addPlayer
        case player(String)

        var id: String {
            switch self {
            case .entry: "entry"
            case .chart: "chart"
            case .settings: "settings"
            case .addPlayer: "addPlayer"
            case let .player(id): "player-\(id)"
            }
        }
    }

    @Environment(GameStore.self) private var store
    @State private var sheet: ActiveSheet?
    @State private var toast: String?
    @State private var knock: TurnRecord?

    var body: some View {
        if let game = store.game, let view = store.view {
            ZStack {
                NavigationStack {
                    scoreboard(view)
                        .background { FeltBackground() }
                        .safeAreaInset(edge: .bottom) { bottomBar(view) }
                        .toolbar { toolbar(game, view) }
                        .navigationBarTitleDisplayMode(.inline)
                }

                if let knock {
                    KnockOverlay(record: knock, view: view, suddenDeath: game.suddenDeath) {
                        withAnimation(.smooth) { self.knock = nil }
                    }
                    .transition(.opacity)
                }
            }
            .foregroundStyle(Theme.cream)
            .sheet(item: $sheet) { content(for: $0, view: view) }
            .task(id: toast) {
                guard toast != nil else { return }
                try? await Task.sleep(for: .seconds(5))
                if !Task.isCancelled { withAnimation(.smooth) { toast = nil } }
            }
        }
    }

    @ToolbarContentBuilder
    private func toolbar(_ game: Game, _ view: GameView) -> some ToolbarContent {
        ToolbarItem(placement: .principal) {
            VStack(spacing: 1) {
                Text("Tour \(view.currentRound)").font(.headline.monospacedDigit())
                if game.suddenDeath {
                    Text("MORT SUBITE")
                        .font(.caption2.weight(.black))
                        .tracking(1)
                        .foregroundStyle(Theme.brick)
                }
            }
        }
        ToolbarItemGroup(placement: .topBarTrailing) {
            Button("Progression", systemImage: "chart.xyaxis.line") { sheet = .chart }
            Button("Réglages", systemImage: "gearshape") { sheet = .settings }
        }
    }

    private func scoreboard(_ view: GameView) -> some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                if let error = store.writeError {
                    Text("Sauvegarde impossible (\(error)). La partie reste jouable, mais pourrait ne pas survivre à une fermeture.")
                        .font(.caption)
                        .foregroundStyle(Theme.brick)
                }
                ForEach(view.standings) { state in
                    Button { sheet = .player(state.id) } label: {
                        ScoreRow(state: state, isCurrent: state.id == view.currentPlayerId)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(16)
            .animation(.smooth, value: view.standings.map(\.id))
        }
    }

    private func bottomBar(_ view: GameView) -> some View {
        GlassEffectContainer(spacing: 10) {
            VStack(spacing: 10) {
                if let toast, store.undoLabel != nil {
                    undoBar(toast)
                }

                if let current = view.current {
                    PrimaryButton(title: "\(current.player.emoji) \(current.player.name) — saisir") {
                        Haptics.play(.tap, store.settings)
                        sheet = .entry
                    }
                } else {
                    Text("Plus aucun joueur en partie.")
                        .font(.subheadline)
                        .padding()
                        .glassEffect()
                }

                NavigationLink {
                    ScoreSheetScreen()
                } label: {
                    Text(view.rows.isEmpty ? "Le carnet" : "Le carnet · \(view.rows.count.counted("tour"))")
                        .font(.footnote.weight(.bold))
                        .padding(.horizontal, 8)
                }
                .buttonStyle(.glass)
            }
        }
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
    }

    private func undoBar(_ message: String) -> some View {
        HStack {
            Text(message).font(.footnote)
            Spacer()
            Button("Annuler", systemImage: "arrow.uturn.backward") {
                withAnimation(.smooth) {
                    store.undo()
                    toast = nil
                }
            }
            .font(.footnote.weight(.black))
            .foregroundStyle(Theme.brassBright)
            .frame(minHeight: 44)
        }
        .padding(.horizontal, 18)
        .glassEffect(.regular, in: .capsule)
        .transition(.blurReplace)
    }

    @ViewBuilder
    private func content(for sheet: ActiveSheet, view: GameView) -> some View {
        switch sheet {
        case .entry:
            if let current = view.current {
                ScoreEntryView(state: current, onSubmit: submit)
                    .presentationDetents([.large])
            }
        case .chart:
            NavigationStack {
                ProgressChart(states: view.states)
                    .padding()
                    .navigationTitle("Progression")
                    .navigationBarTitleDisplayMode(.inline)
            }
            .presentationDetents([.medium, .large])
        case .settings:
            GameSettingsView { self.sheet = .addPlayer }
                .presentationDetents([.medium, .large])
        case .addPlayer:
            AddToGameView(view: view)
                .presentationDetents([.medium, .large])
        case let .player(id):
            if let state = view.state(of: id) {
                PlayerActionsView(state: state, isCurrent: id == view.currentPlayerId)
                    .presentationDetents([.medium])
            }
        }
    }

    private func submit(_ raw: Int) {
        sheet = nil
        guard let record = store.submit(raw) else { return }
        withAnimation(.smooth) {
            toast = record.kind == .noOpen
                ? "sous les \(Rules.openingThreshold) : compteur inchangé"
                : "\(raw.points) enregistré"
        }
        guard !record.knocked.isEmpty else { return }
        Task {
            // Laisse la feuille de saisie se refermer avant la scène.
            try? await Task.sleep(for: .seconds(0.35))
            withAnimation(.smooth) { knock = record }
        }
    }
}

private struct ScoreRow: View {
    let state: PlayerState
    let isCurrent: Bool

    var body: some View {
        HStack(spacing: 12) {
            Text(state.player.emoji).font(.title2).frame(width: 36)

            VStack(alignment: .leading, spacing: 4) {
                HStack(alignment: .firstTextBaseline, spacing: 8) {
                    Text(state.player.name).font(.headline).lineLimit(1)
                    if isCurrent {
                        Text("À TOI")
                            .font(.caption2.weight(.black))
                            .foregroundStyle(Theme.brass)
                    }
                }
                Text(state.opened
                    ? "reste \((Rules.goal - state.total).points)"
                    : "compteur non ouvert · \(Rules.openingThreshold) requis")
                    .font(.caption)
                    .foregroundStyle(Theme.creamDim)
                ProgressView(value: Double(state.total), total: Double(Rules.goal))
                    .tint(Theme.color(of: state.player))
            }

            Text(state.total.points)
                .font(.title2.weight(.black).monospacedDigit())
                .contentTransition(.numericText(value: Double(state.total)))
        }
        .padding(14)
        .background(
            isCurrent ? Theme.brass.opacity(0.14) : Theme.felt800.opacity(0.75),
            in: .rect(cornerRadius: 22)
        )
        .overlay {
            RoundedRectangle(cornerRadius: 22).stroke(isCurrent ? Theme.brass : .clear)
        }
        .contentShape(.rect)
        .animation(.smooth, value: state.total)
    }
}
