import Foundation

struct Player: Codable, Identifiable, Hashable {
    var id: String
    var name: String
    var emoji: String
    var colorIndex: Int
}

struct Team: Codable, Identifiable, Hashable {
    var id: String
    var name: String
    /// L'ordre des identifiants est l'ordre de jeu.
    var playerIds: [String]
    var createdAt: Date
    var lastPlayedAt: Date?
    /// Dernier choix de mort subite de cette tablée.
    var suddenDeath: Bool = false
}

struct Settings: Codable, Equatable {
    var haptics = true
}

enum GameEvent: Codable, Hashable {
    case turn(playerId: String, raw: Int, at: Date)
    case skip(playerId: String)
    case remove(playerId: String)
    case join(player: Player)
}

struct Game: Codable, Hashable {
    var id: String
    var createdAt: Date
    var players: [Player]
    var firstPlayerId: String
    /// Figée au lancement : l'état est rejoué depuis le journal, la changer en
    /// cours de route réécrirait les tours déjà joués.
    var suddenDeath: Bool
    /// Journal chronologique, seule source de vérité.
    var events: [GameEvent] = []
}

enum TurnKind {
    case score, miss, noOpen, bounce, win
}

struct TurnOutcome {
    var total: Int
    var opened: Bool
    var applied: Int
    var kind: TurnKind
}

/// Un joueur renvoyé en arrière parce qu'un autre est tombé sur son score.
struct Knock: Hashable {
    var playerId: String
    var from: Int
    var to: Int
}

struct TurnRecord {
    var playerId: String
    var row: Int
    var raw: Int
    var applied: Int
    var totalAfter: Int
    var kind: TurnKind
    var at: Date
    var knocked: [Knock]
}

struct PlayerState: Identifiable {
    var player: Player
    var total = 0
    var opened = false
    var removed = false
    var turnsPlayed = 0
    /// Total après chaque tour de la partie, tous joueurs confondus.
    var curve = [0]
    /// Totaux réellement occupés, sans répétition.
    var trail = [0]

    var id: String { player.id }
}

struct GameView {
    var states: [PlayerState]
    var standings: [PlayerState]
    var records: [TurnRecord]
    var rows: [[TurnRecord?]]
    var currentPlayerId: String?
    var currentRound: Int
    var winnerId: String?

    var isFinished: Bool { winnerId != nil }
    var current: PlayerState? { state(of: currentPlayerId) }
    var winner: PlayerState? { state(of: winnerId) }

    func state(of id: String?) -> PlayerState? {
        guard let id else { return nil }
        return states.first { $0.id == id }
    }
}

struct GameStats {
    struct Count {
        var playerId: String
        var count: Int
    }

    var rounds: Int
    var duration: TimeInterval
    var bestTurn: TurnRecord?
    var winnerAverage: Int?
    var mostMisses: Count?
    var mostBounces: Count?
}
