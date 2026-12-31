import SwiftUI

struct SetupView: View {
    @Environment(GameStore.self) private var store
    @State private var selectedId: String?
    @State private var editing: Team?

    private var current: Team? {
        store.sortedTeams.first { $0.id == selectedId } ?? store.sortedTeams.first
    }

    var body: some View {
        let players = current.map { store.players(of: $0) } ?? []

        VStack(spacing: 0) {
            header

            Spacer(minLength: 16)

            VStack(alignment: .leading, spacing: 14) {
                SectionLabel(store.teams.isEmpty ? "Aucune équipe" : "Avec qui joues-tu ?")
                    .padding(.horizontal, 20)
                teamCarousel
            }

            if let current {
                lineup(players)
                Button("Modifier l’équipe") { editing = current }
                    .font(.footnote.weight(.bold))
                    .foregroundStyle(Theme.creamDim)
                    .frame(minHeight: 44)
            } else {
                Text("Crée une équipe pour ta tablée : elle sera là aux prochaines parties.")
                    .font(.subheadline)
                    .foregroundStyle(Theme.creamDim)
                    .multilineTextAlignment(.center)
                    .padding(24)
            }

            Spacer(minLength: 16)

            VStack(spacing: 14) {
                if let current { suddenDeathRow(current) }
                PrimaryButton(title: startTitle(players.count)) {
                    if let current { store.start(team: current) }
                }
                .disabled(players.count < 2)
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 12)
        }
        .foregroundStyle(Theme.cream)
        .sheet(item: $editing) { team in
            TeamFormView(team: team) { selectedId = $0 }
        }
    }

    private func startTitle(_ count: Int) -> String {
        count >= 2 ? "C’est parti · \(count.counted("joueur"))" : "Une équipe de 2 joueurs minimum"
    }

    private var header: some View {
        VStack(spacing: 14) {
            HStack(alignment: .bottom, spacing: 8) {
                Image(systemName: "die.face.1.fill").rotationEffect(.degrees(-12))
                Image(systemName: "die.face.5.fill").rotationEffect(.degrees(6)).offset(y: 4)
            }
            .font(.system(size: 42))
            .foregroundStyle(Theme.paper)
            .shadow(color: .black.opacity(0.45), radius: 10, y: 7)
            .accessibilityHidden(true)

            Text(verbatim: "5000")
                .font(.system(size: 78, weight: .semibold, design: .serif))
                .foregroundStyle(Theme.brass)
        }
        .padding(.top, 24)
    }

    private var teamCarousel: some View {
        ScrollView(.horizontal) {
            GlassEffectContainer(spacing: 12) {
                HStack(spacing: 12) {
                    ForEach(store.sortedTeams) { team in
                        teamCard(team)
                    }
                    newTeamCard
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 4)
            }
        }
        .scrollIndicators(.hidden)
        .scrollClipDisabled()
    }

    private var newTeamCard: some View {
        Button {
            editing = Team(id: UUID().uuidString, name: "", playerIds: [], createdAt: .now)
        } label: {
            VStack(spacing: 8) {
                Image(systemName: "plus").font(.title2)
                Text("Nouvelle équipe").font(.subheadline.weight(.bold))
            }
            .foregroundStyle(Theme.creamDim)
            .frame(width: 160, height: 112)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .glassEffect(.clear.interactive(), in: .rect(cornerRadius: 26))
    }

    private func teamCard(_ team: Team) -> some View {
        let members = store.players(of: team)
        let isCurrent = team.id == current?.id
        let glass: Glass = isCurrent ? .regular.tint(Theme.brass.opacity(0.35)) : .regular

        return Button {
            Haptics.play(.tap, store.settings)
            withAnimation(.smooth) { selectedId = team.id }
        } label: {
            VStack(alignment: .leading, spacing: 10) {
                Text(team.name).font(.headline).lineLimit(1)
                Text(members.isEmpty ? "vide" : members.prefix(5).map(\.emoji).joined())
                    .font(.title3)
                    .lineLimit(1)
                Text(members.count.counted("joueur"))
                    .font(.caption)
                    .foregroundStyle(Theme.creamDim)
            }
            .padding(16)
            .frame(width: 160, height: 112, alignment: .leading)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .glassEffect(glass.interactive(), in: .rect(cornerRadius: 26))
        .accessibilityAddTraits(isCurrent ? .isSelected : [])
    }

    private func lineup(_ players: [Player]) -> some View {
        ScrollView(.horizontal) {
            HStack(spacing: 8) {
                ForEach(Array(players.enumerated()), id: \.element.id) { index, player in
                    HStack(spacing: 6) {
                        Text("\(index + 1)")
                            .font(.caption2.weight(.black))
                            .foregroundStyle(Theme.felt950)
                            .frame(width: 20, height: 20)
                            .background(Theme.color(of: player), in: .circle)
                        Text("\(player.emoji) \(player.name)").font(.footnote.weight(.semibold))
                    }
                    .padding(.vertical, 5)
                    .padding(.leading, 6)
                    .padding(.trailing, 12)
                    .background(.white.opacity(0.08), in: .capsule)
                }
            }
            .padding(.horizontal, 20)
        }
        .scrollIndicators(.hidden)
        .padding(.top, 16)
    }

    private func suddenDeathRow(_ team: Team) -> some View {
        let isOn = Binding(
            get: { team.suddenDeath },
            set: { (value: Bool) in
                Haptics.play(.tap, store.settings)
                var updated = team
                updated.suddenDeath = value
                store.saveTeam(updated)
            }
        )

        return Toggle(isOn: isOn) {
            VStack(alignment: .leading, spacing: 2) {
                Text("Mort subite").font(.subheadline.weight(.bold))
                Text(team.suddenDeath
                    ? "Score pris par un autre : retour à zéro."
                    : "Score pris par un autre : retour au score précédent.")
                    .font(.caption)
                    .foregroundStyle(Theme.creamDim)
            }
        }
        .tint(Theme.brass)
        .padding(.horizontal, 18)
        .padding(.vertical, 12)
        .glassEffect(.regular, in: .rect(cornerRadius: 26))
    }
}
