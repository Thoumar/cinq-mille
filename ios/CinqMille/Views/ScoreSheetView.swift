import SwiftUI

struct ScoreSheetScreen: View {
    @Environment(GameStore.self) private var store

    var body: some View {
        if let view = store.view {
            VStack(alignment: .leading, spacing: 12) {
                ScoreSheetView(view: view)
                Text("Un score barré est un tour sous les \(Rules.openingThreshold) avant ouverture : il ne compte pas. Un « ↰ » signale un rebond au-dessus de \(Rules.goal.points).")
                    .font(.caption)
                    .foregroundStyle(Theme.creamDim)
            }
            .padding(16)
            .frame(maxHeight: .infinity, alignment: .top)
            .background { FeltBackground() }
            .navigationTitle("Le carnet")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

/// Le carnet, seule surface « papier » : une colonne par joueur, une ligne par tour.
struct ScoreSheetView: View {
    let view: GameView

    private let roundWidth: CGFloat = 52
    private let columnWidth: CGFloat = 84

    var body: some View {
        ScrollView(.horizontal) {
            ScrollView {
                LazyVStack(spacing: 0, pinnedViews: [.sectionHeaders, .sectionFooters]) {
                    Section {
                        ForEach(view.rows.indices, id: \.self) { round(at: $0) }
                    } header: {
                        row(title: "TOUR") { state in
                            VStack(spacing: 2) {
                                Text(state.player.emoji).font(.title3)
                                Text(state.removed ? "parti" : state.player.name)
                                    .font(.caption2.weight(.semibold))
                                    .lineLimit(1)
                            }
                        }
                    } footer: {
                        row(title: "TOTAL") { state in
                            Text(state.total.points).font(.headline.weight(.black).monospacedDigit())
                        }
                    }
                }
            }
        }
        .scrollIndicators(.hidden)
        .foregroundStyle(Theme.ink)
        .background(Theme.paper)
        .clipShape(.rect(cornerRadius: 22))
    }

    private func round(at index: Int) -> some View {
        HStack(spacing: 0) {
            Text("\(index + 1)")
                .font(.caption.weight(.bold))
                .foregroundStyle(Theme.inkSoft)
                .frame(width: roundWidth)
            ForEach(view.states.indices, id: \.self) { column in
                cell(view.rows[index][column]).frame(width: columnWidth)
            }
        }
        .frame(height: 42)
        .overlay(alignment: .top) { Theme.paperLine.frame(height: 1) }
    }

    private func row<Content: View>(
        title: String,
        @ViewBuilder content: @escaping (PlayerState) -> Content
    ) -> some View {
        HStack(spacing: 0) {
            Text(title)
                .font(.caption2.weight(.bold))
                .foregroundStyle(Theme.inkSoft)
                .frame(width: roundWidth)
            ForEach(view.states) { state in
                content(state)
                    .frame(width: columnWidth)
                    .opacity(state.removed ? 0.35 : 1)
            }
        }
        .frame(height: 58)
        .background(Theme.paper)
    }

    @ViewBuilder
    private func cell(_ record: TurnRecord?) -> some View {
        if let record {
            switch record.kind {
            case .noOpen: Text(record.raw.points).strikethrough().foregroundStyle(Theme.inkSoft)
            case .miss: Text("—").foregroundStyle(Theme.inkSoft)
            case .bounce: Text("\(record.raw.points) ↰").foregroundStyle(Color(hex: 0xB3402F))
            case .win: Text("\(record.raw.points) 🏆").fontWeight(.black)
            case .score: Text(record.raw.points)
            }
        } else {
            Text("·").foregroundStyle(Theme.inkSoft.opacity(0.4))
        }
    }
}
