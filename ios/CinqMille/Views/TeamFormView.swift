import SwiftUI

/// Création et modification d'une équipe : nom, membres, ordre de passage.
struct TeamFormView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let team: Team
    let onSaved: (String) -> Void

    @State private var name: String
    @State private var picked: [String]
    @State private var isAddingPlayer = false
    @State private var isConfirmingDelete = false
    @State private var playerToDelete: Player?

    init(team: Team, onSaved: @escaping (String) -> Void) {
        self.team = team
        self.onSaved = onSaved
        _name = State(initialValue: team.name)
        _picked = State(initialValue: team.playerIds)
    }

    private var isExisting: Bool { store.teams.contains { $0.id == team.id } }
    private var trimmedName: String { name.trimmingCharacters(in: .whitespaces) }
    private var members: [String] {
        picked.filter { id in store.roster.contains { $0.id == id } }
    }
    private var isDeletingPlayer: Binding<Bool> {
        Binding(get: { playerToDelete != nil }, set: { if !$0 { playerToDelete = nil } })
    }

    var body: some View {
        NavigationStack {
            form
                .scrollContentBackground(.hidden)
                .navigationTitle(isExisting ? "Modifier l’équipe" : "Nouvelle équipe")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Fermer", systemImage: "xmark") { dismiss() }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Enregistrer", systemImage: "checkmark", action: save)
                            .disabled(members.count < 2 || trimmedName.isEmpty)
                    }
                }
                .confirmationDialog("Supprimer cette équipe ?", isPresented: $isConfirmingDelete) {
                    Button("Supprimer l’équipe", role: .destructive) {
                        store.deleteTeam(team.id)
                        dismiss()
                    }
                }
                .alert("Supprimer ce joueur ?", isPresented: isDeletingPlayer, presenting: playerToDelete) { player in
                    Button("Supprimer \(player.name)", role: .destructive) {
                        picked.removeAll { $0 == player.id }
                        store.deletePlayer(player.id)
                    }
                    Button("Annuler", role: .cancel) {}
                } message: { _ in
                    Text("Il disparaît de toutes les équipes.")
                }
                .sheet(isPresented: $isAddingPlayer) {
                    NewPlayerView { picked.append($0.id) }
                }
        }
    }

    private var form: some View {
        Form {
            Section("Nom de l’équipe") {
                TextField("Le chalet", text: $name)
                    .textInputAutocapitalization(.words)
                    .autocorrectionDisabled()
            }

            Section {
                ForEach(store.roster) { player in
                    playerRow(player)
                }
                Button("Nouveau joueur", systemImage: "plus") { isAddingPlayer = true }
            } header: {
                Text("Membres, dans l’ordre de passage")
            } footer: {
                Text("Touche les joueurs dans l’ordre où ils jouent. Balaie un nom pour le supprimer.")
            }

            if isExisting {
                Section {
                    Button("Supprimer l’équipe", role: .destructive) { isConfirmingDelete = true }
                }
            }
        }
    }

    private func playerRow(_ player: Player) -> some View {
        let rank = members.firstIndex(of: player.id)

        return Button {
            Haptics.play(.tap, store.settings)
            if rank == nil {
                picked.append(player.id)
            } else {
                picked.removeAll { $0 == player.id }
            }
        } label: {
            HStack(spacing: 12) {
                Text(player.emoji).font(.title2)
                Text(player.name).foregroundStyle(Theme.cream)
                Spacer()
                if let rank {
                    Text("\(rank + 1)")
                        .font(.caption.weight(.black))
                        .foregroundStyle(Theme.felt950)
                        .frame(width: 26, height: 26)
                        .background(Theme.color(of: player), in: .circle)
                }
            }
        }
        .accessibilityAddTraits(rank == nil ? [] : .isSelected)
        .swipeActions {
            Button("Supprimer", systemImage: "trash") { playerToDelete = player }
                .tint(.red)
        }
    }

    private func save() {
        var updated = team
        updated.name = trimmedName
        updated.playerIds = members
        store.saveTeam(updated)
        onSaved(updated.id)
        dismiss()
    }
}

struct NewPlayerView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let onCreated: (Player) -> Void

    @State private var name = ""
    @State private var picked: String?
    @FocusState private var isNameFocused: Bool

    private var taken: Set<String> { Set(store.roster.map(\.emoji)) }
    private var emoji: String {
        picked ?? Theme.emojis.first { !taken.contains($0) } ?? Theme.emojis[0]
    }
    private var trimmedName: String { name.trimmingCharacters(in: .whitespaces) }

    var body: some View {
        NavigationStack {
            Form {
                Section("Prénom") {
                    TextField("Thomas", text: $name)
                        .textInputAutocapitalization(.words)
                        .autocorrectionDisabled()
                        .focused($isNameFocused)
                }
                Section("Son emoji") {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 6), spacing: 8) {
                        ForEach(Theme.emojis, id: \.self) { candidate in
                            emojiButton(candidate)
                        }
                    }
                }
            }
            .scrollContentBackground(.hidden)
            .navigationTitle("Nouveau joueur")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Fermer", systemImage: "xmark") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Ajouter", systemImage: "checkmark") {
                        onCreated(store.createPlayer(name: trimmedName, emoji: emoji))
                        dismiss()
                    }
                    .disabled(trimmedName.isEmpty)
                }
            }
            .onAppear { isNameFocused = true }
        }
    }

    private func emojiButton(_ candidate: String) -> some View {
        let isTaken = taken.contains(candidate)

        return Button { picked = candidate } label: {
            Text(candidate)
                .font(.title2)
                .frame(maxWidth: .infinity, minHeight: 44)
                .background(
                    candidate == emoji ? Theme.brass.opacity(0.35) : .clear,
                    in: .rect(cornerRadius: 12)
                )
        }
        .buttonStyle(.plain)
        .disabled(isTaken)
        .opacity(isTaken ? 0.2 : 1)
    }
}
