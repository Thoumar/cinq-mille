import Foundation
import Observation

@Observable
final class GameStore {
    enum Phase {
        case setup, drawing, playing, finished
    }

    private(set) var roster: [Player]
    private(set) var teams: [Team]
    private(set) var game: Game? {
        didSet { view = game.map(Engine.view) }
    }
    private(set) var view: GameView?
    private(set) var isDrawing = false
    /// Une écriture a échoué : la partie reste jouable, mais n'est pas sauvegardée.
    private(set) var writeError: String?
    var settings: Settings {
        didSet { persist(settings, .settings) }
    }

    private let persistence = Persistence()

    init() {
        roster = persistence.load([Player].self, .roster) ?? []
        teams = persistence.load([Team].self, .teams) ?? []
        settings = persistence.load(Settings.self, .settings) ?? Settings()
        let saved = persistence.load(Game.self, .game)
        game = saved
        view = saved.map(Engine.view)
    }

    var phase: Phase {
        guard let view else { return .setup }
        if isDrawing { return .drawing }
        return view.isFinished ? .finished : .playing
    }

    /// La dernière équipe jouée en tête.
    var sortedTeams: [Team] {
        teams.sorted { a, b in
            let (lastA, lastB) = (a.lastPlayedAt ?? .distantPast, b.lastPlayedAt ?? .distantPast)
            return lastA == lastB ? a.createdAt > b.createdAt : lastA > lastB
        }
    }

    func players(of team: Team) -> [Player] {
        team.playerIds.compactMap { id in roster.first { $0.id == id } }
    }

    // MARK: Roster et équipes

    func createPlayer(name: String, emoji: String) -> Player {
        let player = Player(
            id: UUID().uuidString,
            name: name.trimmingCharacters(in: .whitespaces),
            emoji: emoji,
            colorIndex: roster.count
        )
        roster.append(player)
        persist(roster, .roster)
        return player
    }

    func deletePlayer(_ id: String) {
        roster.removeAll { $0.id == id }
        persist(roster, .roster)
    }

    func saveTeam(_ team: Team) {
        if let index = teams.firstIndex(where: { $0.id == team.id }) {
            teams[index] = team
        } else {
            teams.append(team)
        }
        persist(teams, .teams)
    }

    func deleteTeam(_ id: String) {
        teams.removeAll { $0.id == id }
        persist(teams, .teams)
    }

    // MARK: Partie

    func start(team: Team) {
        start(players: players(of: team), suddenDeath: team.suddenDeath)
        var played = team
        played.lastPlayedAt = .now
        saveTeam(played)
    }

    private func start(players: [Player], suddenDeath: Bool) {
        guard players.count >= 2, let first = players.randomElement() else { return }
        isDrawing = true
        game = Game(
            id: UUID().uuidString,
            createdAt: .now,
            players: players,
            firstPlayerId: first.id,
            suddenDeath: suddenDeath
        )
        saveGame()
    }

    func finishDrawing() {
        isDrawing = false
    }

    /// Enregistre un tour et renvoie sa ligne, pour la mise en scène des reculs.
    func submit(_ raw: Int) -> TurnRecord? {
        guard let view, !view.isFinished,
              let current = view.currentPlayerId,
              Rules.rejection(for: raw) == nil
        else { return nil }

        append(.turn(playerId: current, raw: raw, at: .now))
        guard let record = self.view?.records.last else { return nil }

        switch record.kind {
        case .win: Haptics.play(.win, settings)
        case .bounce: Haptics.play(.bounce, settings)
        case _ where !record.knocked.isEmpty: Haptics.play(.bounce, settings)
        case .miss, .noOpen: Haptics.play(.miss, settings)
        case .score: Haptics.play(.validate, settings)
        }
        return record
    }

    func skipCurrent() {
        guard let current = view?.currentPlayerId else { return }
        append(.skip(playerId: current))
    }

    func remove(_ playerId: String) {
        append(.remove(playerId: playerId))
    }

    func join(_ player: Player) {
        append(.join(player: player))
    }

    var undoLabel: String? {
        switch game?.events.last {
        case .turn: "le dernier score"
        case .skip: "le tour passé"
        case .remove: "le retrait du joueur"
        case .join: "l’ajout du joueur"
        case nil: nil
        }
    }

    func undo() {
        guard game?.events.isEmpty == false else { return }
        game?.events.removeLast()
        saveGame()
    }

    func abandon() {
        isDrawing = false
        game = nil
        persistence.delete(.game)
    }

    func rematch() {
        guard let game, let view else { return }
        start(
            players: view.states.filter { !$0.removed }.map(\.player),
            suddenDeath: game.suddenDeath
        )
    }

    // MARK: Écriture

    private func append(_ event: GameEvent) {
        game?.events.append(event)
        saveGame()
    }

    private func saveGame() {
        if let game { persist(game, .game) }
    }

    private func persist<T: Encodable>(_ value: T, _ key: Persistence.Key) {
        do {
            try persistence.save(value, key)
            writeError = nil
        } catch {
            writeError = error.localizedDescription
        }
    }
}
