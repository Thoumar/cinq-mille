import Foundation

/// Les règles du 5000, identiques à `lib/rules.ts`.
enum Rules {
    /// Total à atteindre exactement pour gagner.
    static let goal = 5000
    /// Score minimum d'un tour pour ouvrir son compteur, 500 inclus.
    static let openingThreshold = 500
    static let scoreStep = 50
    static let maxScoreInput = 99_999

    /// `nil` si le score est saisissable, sinon la raison du refus.
    static func rejection(for raw: Int) -> String? {
        if raw < 0 { return "score négatif impossible" }
        if raw > maxScoreInput { return "score trop grand" }
        if raw % scoreStep != 0 { return "doit être un multiple de \(scoreStep)" }
        return nil
    }
}
