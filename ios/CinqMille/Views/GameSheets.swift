import SwiftUI

struct GameSettingsView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    @State private var isConfirmingAbandon = false

    let onAddPlayer: () -> Void

    var body: some View {
        @Bindable var store = store

        NavigationStack {
            Form {
                Section {
                    if let undoLabel = store.undoLabel {
                        Button("Annuler \(undoLabel)", systemImage: "arrow.uturn.backward") {
                            store.undo()
                            dismiss()
                        }
                    }
                    Button("Ajouter un joueur", systemImage: "person.badge.plus", action: onAddPlayer)
                }
                Section {
                    LabeledContent("Mort subite", value: store.game?.suddenDeath == true ? "activée" : "désactivée")
                    Toggle("Vibration", isOn: $store.settings.haptics)
                } footer: {
                    Text("La mort subite se choisit avant de lancer la partie.")
                }
                Section {
                    Button("Abandonner la partie", role: .destructive) { isConfirmingAbandon = true }
                }
            }
            .scrollContentBackground(.hidden)
            .navigationTitle("Réglages")
            .navigationBarTitleDisplayMode(.inline)
            .confirmationDialog(
                "La partie sera définitivement effacée.",
                isPresented: $isConfirmingAbandon,
                titleVisibility: .visible
            ) {
                Button("Abandonner la partie", role: .destructive) {
                    dismiss()
                    store.abandon()
                }
            }
        }
    }
}

struct AddToGameView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let view: GameView

    var body: some View {
        let outsiders = store.roster.filter { view.state(of: $0.id) == nil }

        NavigationStack {
            Group {
                if outsiders.isEmpty {
                    ContentUnavailableView(
                        "Tout le roster est déjà dans la partie",
                        systemImage: "person.2.fill"
                    )
                } else {
                    Form {
                        Section {
                            ForEach(outsiders) { player in
                                Button("\(player.emoji) \(player.name)") {
                                    store.join(player)
                                    dismiss()
                                }
                            }
                        } footer: {
                            Text("Il entre à 0 point, compteur non ouvert, et joue en fin de tour.")
                        }
                    }
                    .scrollContentBackground(.hidden)
                }
            }
            .navigationTitle("Ajouter un joueur")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

struct PlayerActionsView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let state: PlayerState
    let isCurrent: Bool

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    LabeledContent("Score", value: "\(state.total.points) pts")
                    if !state.opened {
                        Text("Compteur non ouvert").foregroundStyle(Theme.creamDim)
                    }
                }
                if isCurrent {
                    Section {
                        Button("Passer son tour", systemImage: "forward.end") {
                            store.skipCurrent()
                            dismiss()
                        }
                    } footer: {
                        Text("Il revient au tour suivant.")
                    }
                }
                Section {
                    Button("Le retirer de la partie", role: .destructive) {
                        store.remove(state.id)
                        dismiss()
                    }
                } footer: {
                    Text("Ses tours déjà joués restent au carnet.")
                }
            }
            .scrollContentBackground(.hidden)
            .navigationTitle("\(state.player.emoji) \(state.player.name)")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}
