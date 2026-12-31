import Foundation

/// Le moteur de score, portage de `lib/engine.ts` : des fonctions pures qui
/// rejouent le journal d'évènements. Toute évolution de règle doit être faite des
/// deux côtés.
enum Engine {
    static func resolveTurn(total: Int, opened: Bool, raw: Int) -> TurnOutcome {
        if !opened && raw < Rules.openingThreshold {
            return TurnOutcome(total: total, opened: false, applied: 0, kind: raw == 0 ? .miss : .noOpen)
        }

        let sum = total + raw
        if sum > Rules.goal {
            let bounced = max(0, Rules.goal - (sum - Rules.goal))
            return TurnOutcome(total: bounced, opened: true, applied: bounced - total, kind: .bounce)
        }

        let kind: TurnKind = sum == Rules.goal ? .win : (raw == 0 ? .miss : .score)
        return TurnOutcome(total: sum, opened: true, applied: raw, kind: kind)
    }

    /// Tomber pile sur le score d'un adversaire le renvoie à son score précédent, ou
    /// à zéro en mort subite. Le zéro ne déclenche rien, un joueur non ouvert n'est ni
    /// tireur ni cible, et il n'y a pas de réaction en chaîne.
    private static func collide(
        shooterIndex: Int,
        states: inout [PlayerState],
        suddenDeath: Bool
    ) -> [Knock] {
        let shooter = states[shooterIndex]
        guard shooter.opened, shooter.total > 0 else { return [] }

        var knocked: [Knock] = []
        for index in states.indices where index != shooterIndex {
            guard !states[index].removed,
                  states[index].opened,
                  states[index].total == shooter.total
            else { continue }

            let from = states[index].total
            if suddenDeath {
                states[index].trail = [0]
            } else {
                states[index].trail.removeLast()
            }
            let to = states[index].trail.last ?? 0
            states[index].total = to
            knocked.append(Knock(playerId: states[index].id, from: from, to: to))
        }
        return knocked
    }

    static func view(_ game: Game) -> GameView {
        var states = game.players.map { PlayerState(player: $0) }
        var records: [TurnRecord] = []
        var current: String? = game.firstPlayerId
        var winnerId: String?
        var step = 0

        func index(of id: String) -> Int? {
            states.firstIndex { $0.id == id }
        }

        func next(after id: String) -> String? {
            guard let start = index(of: id) else {
                return states.first { !$0.removed }?.id
            }
            for offset in 1...states.count {
                let candidate = states[(start + offset) % states.count]
                if !candidate.removed { return candidate.id }
            }
            return nil
        }

        replay: for event in game.events {
            switch event {
            case let .turn(playerId, raw, at):
                guard let i = index(of: playerId) else { continue replay }
                let before = states[i].total
                let outcome = resolveTurn(total: before, opened: states[i].opened, raw: raw)
                states[i].total = outcome.total
                states[i].opened = outcome.opened
                states[i].turnsPlayed += 1
                if outcome.total != before { states[i].trail.append(outcome.total) }

                let knocked = outcome.kind == .win
                    ? []
                    : collide(shooterIndex: i, states: &states, suddenDeath: game.suddenDeath)

                records.append(TurnRecord(
                    playerId: playerId,
                    row: states[i].turnsPlayed - 1,
                    raw: raw,
                    applied: outcome.applied,
                    totalAfter: outcome.total,
                    kind: outcome.kind,
                    at: at,
                    knocked: knocked
                ))

                step += 1
                for j in states.indices { states[j].curve.append(states[j].total) }

                if outcome.kind == .win {
                    winnerId = playerId
                    current = playerId
                    break replay
                }
                current = next(after: playerId)

            case let .skip(playerId):
                current = next(after: playerId)

            case let .remove(playerId):
                guard let i = index(of: playerId) else { continue replay }
                states[i].removed = true
                if current == playerId { current = next(after: playerId) }

            case let .join(player):
                guard index(of: player.id) == nil else { continue replay }
                var joined = PlayerState(player: player)
                joined.curve = Array(repeating: 0, count: step + 1)
                states.append(joined)
            }
        }

        let rowCount = states.map(\.turnsPlayed).max() ?? 0
        let columns = Dictionary(uniqueKeysWithValues: states.enumerated().map { ($1.id, $0) })
        var rows = Array(
            repeating: [TurnRecord?](repeating: nil, count: states.count),
            count: rowCount
        )
        for record in records {
            if let column = columns[record.playerId] { rows[record.row][column] = record }
        }

        let standings = states.enumerated()
            .filter { !$0.element.removed }
            .sorted { a, b in
                a.element.total == b.element.total
                    ? a.offset < b.offset
                    : a.element.total > b.element.total
            }
            .map(\.element)

        let currentState = states.first { $0.id == current }
        return GameView(
            states: states,
            standings: standings,
            records: records,
            rows: rows,
            currentPlayerId: currentState?.removed == false ? current : nil,
            currentRound: winnerId == nil ? (currentState?.turnsPlayed ?? 0) + 1 : max(1, rowCount),
            winnerId: winnerId
        )
    }

    static func stats(_ game: Game) -> GameStats {
        let v = view(game)

        func top(_ kind: TurnKind) -> GameStats.Count? {
            var best: GameStats.Count?
            for state in v.states {
                let count = v.records.count { $0.playerId == state.id && $0.kind == kind }
                if count > (best?.count ?? 0) {
                    best = GameStats.Count(playerId: state.id, count: count)
                }
            }
            return best
        }

        let winnerRaws = v.records.filter { $0.playerId == v.winnerId }.map(\.raw)
        let average = winnerRaws.isEmpty
            ? nil
            : Int((Double(winnerRaws.reduce(0, +)) / Double(winnerRaws.count)).rounded())

        return GameStats(
            rounds: v.rows.count,
            duration: max(0, (v.records.last?.at ?? game.createdAt).timeIntervalSince(game.createdAt)),
            bestTurn: v.records.filter { $0.kind != .noOpen && $0.raw > 0 }.max { $0.raw < $1.raw },
            winnerAverage: average,
            mostMisses: top(.miss),
            mostBounces: top(.bounce)
        )
    }
}
