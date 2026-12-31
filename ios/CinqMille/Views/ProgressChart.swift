import Charts
import SwiftUI

/// Un point par tour de la partie, tous joueurs confondus : un recul se voit à
/// l'instant où il se produit.
struct ProgressChart: View {
    let states: [PlayerState]

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Chart(states) { state in
                ForEach(Array(state.curve.enumerated()), id: \.offset) { step, total in
                    LineMark(
                        x: .value("Tour", step),
                        y: .value("Score", total),
                        series: .value("Joueur", state.id)
                    )
                }
                .foregroundStyle(Theme.color(of: state.player))
                .lineStyle(StrokeStyle(lineWidth: 2.5, lineCap: .round, lineJoin: .round))
            }
            .chartYScale(domain: 0...Rules.goal)
            .chartXAxis(.hidden)
            .frame(height: 200)

            ScrollView(.horizontal) {
                HStack(spacing: 14) {
                    ForEach(states) { state in
                        Label {
                            Text("\(state.player.emoji) \(state.player.name)")
                        } icon: {
                            Circle().fill(Theme.color(of: state.player)).frame(width: 10, height: 10)
                        }
                        .font(.caption)
                    }
                }
            }
            .scrollIndicators(.hidden)
        }
    }
}
