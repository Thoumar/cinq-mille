import UIKit

enum Haptics {
    enum Cue {
        case tap, validate, miss, bounce, win
    }

    static func play(_ cue: Cue, _ settings: Settings) {
        guard settings.haptics else { return }
        switch cue {
        case .tap: UIImpactFeedbackGenerator(style: .light).impactOccurred()
        case .validate: UIImpactFeedbackGenerator(style: .medium).impactOccurred()
        case .miss: UINotificationFeedbackGenerator().notificationOccurred(.warning)
        case .bounce: UINotificationFeedbackGenerator().notificationOccurred(.error)
        case .win: UINotificationFeedbackGenerator().notificationOccurred(.success)
        }
    }
}
