import SwiftUI

@main
struct CinqMilleApp: App {
    @State private var store = GameStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(store)
                .preferredColorScheme(.dark)
                .tint(Theme.brass)
        }
    }
}

struct RootView: View {
    @Environment(GameStore.self) private var store
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ZStack {
            FeltBackground()

            if store.game == nil {
                SetupView()
                    .transition(.opacity)
            } else if store.isDrawing {
                FirstPlayerDrawView()
                    .transition(.opacity)
            } else if store.view?.isFinished == true {
                VictoryView()
                    .transition(.opacity)
            } else {
                GameScreen()
                    .transition(.opacity)
            }
        }
        .animation(.smooth(duration: 0.35), value: store.phase)
        .onChange(of: store.phase, initial: true) { updateIdleTimer() }
        .onChange(of: scenePhase) { updateIdleTimer() }
    }

    /// L'écran reste allumé pendant une partie, comme sur la version web.
    private func updateIdleTimer() {
        UIApplication.shared.isIdleTimerDisabled = store.phase == .playing && scenePhase == .active
    }
}
