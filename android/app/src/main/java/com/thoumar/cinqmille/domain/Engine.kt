package com.thoumar.cinqmille.domain

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Le moteur de score, portage de lib/engine.ts : des fonctions pures qui rejouent le
 * journal d'évènements. Toute évolution de règle doit être faite des deux côtés.
 */
object Engine {
    private class Seat(val player: Player, step: Int = 0) {
        var total = 0
        var opened = false
        var removed = false
        var turnsPlayed = 0
        val curve = MutableList(step + 1) { 0 }

        /** Totaux réellement occupés, sans répétition. */
        val trail = mutableListOf(0)

        fun toState() = PlayerState(player, total, opened, removed, turnsPlayed, curve.toList())
    }

    fun resolveTurn(total: Int, opened: Boolean, raw: Int): TurnOutcome {
        if (!opened && raw < Rules.OPENING_THRESHOLD) {
            val kind = if (raw == 0) TurnKind.MISS else TurnKind.NO_OPEN
            return TurnOutcome(total, opened = false, applied = 0, kind = kind)
        }

        val sum = total + raw
        if (sum > Rules.GOAL) {
            val bounced = max(0, Rules.GOAL - (sum - Rules.GOAL))
            return TurnOutcome(bounced, opened = true, applied = bounced - total, kind = TurnKind.BOUNCE)
        }

        val kind = when {
            sum == Rules.GOAL -> TurnKind.WIN
            raw == 0 -> TurnKind.MISS
            else -> TurnKind.SCORE
        }
        return TurnOutcome(sum, opened = true, applied = raw, kind = kind)
    }

    /**
     * Tomber pile sur le score d'un adversaire le renvoie à son score précédent, ou à
     * zéro en mort subite. Le zéro ne déclenche rien, un joueur non ouvert n'est ni
     * tireur ni cible, et il n'y a pas de réaction en chaîne.
     */
    private fun collide(shooter: Seat, seats: List<Seat>, suddenDeath: Boolean): List<Knock> {
        if (!shooter.opened || shooter.total <= 0) return emptyList()

        return seats
            .filter { it !== shooter && !it.removed && it.opened && it.total == shooter.total }
            .map { victim ->
                val from = victim.total
                if (suddenDeath) {
                    victim.trail.clear()
                    victim.trail.add(0)
                } else {
                    victim.trail.removeAt(victim.trail.lastIndex)
                }
                victim.total = victim.trail.lastOrNull() ?: 0
                Knock(victim.player.id, from, victim.total)
            }
    }

    fun view(game: Game): GameView {
        val seats = game.players.map { Seat(it) }.toMutableList()
        val records = mutableListOf<TurnRecord>()
        var current: String? = game.firstPlayerId
        var winnerId: String? = null
        var step = 0

        fun seatOf(id: String?) = seats.firstOrNull { it.player.id == id }

        fun nextAfter(id: String): String? {
            val start = seats.indexOfFirst { it.player.id == id }
            return (1..seats.size)
                .map { seats[(start + it).mod(seats.size)] }
                .firstOrNull { !it.removed }
                ?.player?.id
        }

        for (event in game.events) {
            if (winnerId != null) break

            when (event) {
                is GameEvent.Turn -> {
                    val seat = seatOf(event.playerId) ?: continue
                    val outcome = resolveTurn(seat.total, seat.opened, event.raw)
                    if (outcome.total != seat.total) seat.trail.add(outcome.total)
                    seat.total = outcome.total
                    seat.opened = outcome.opened
                    seat.turnsPlayed += 1

                    val won = outcome.kind == TurnKind.WIN
                    records += TurnRecord(
                        playerId = event.playerId,
                        row = seat.turnsPlayed - 1,
                        raw = event.raw,
                        applied = outcome.applied,
                        totalAfter = outcome.total,
                        kind = outcome.kind,
                        at = event.at,
                        knocked = if (won) emptyList() else collide(seat, seats, game.suddenDeath),
                    )

                    step += 1
                    seats.forEach { it.curve.add(it.total) }

                    if (won) winnerId = event.playerId
                    current = if (won) event.playerId else nextAfter(event.playerId)
                }

                is GameEvent.Skip -> current = nextAfter(event.playerId)

                is GameEvent.Remove -> {
                    val seat = seatOf(event.playerId) ?: continue
                    seat.removed = true
                    if (current == event.playerId) current = nextAfter(event.playerId)
                }

                is GameEvent.Join ->
                    if (seatOf(event.player.id) == null) seats += Seat(event.player, step)
            }
        }

        val states = seats.map { it.toState() }
        val cells = records.associateBy { it.playerId to it.row }
        val rowCount = states.maxOfOrNull { it.turnsPlayed } ?: 0
        val currentSeat = seatOf(current)

        return GameView(
            states = states,
            standings = states.filter { !it.removed }.sortedByDescending { it.total },
            records = records,
            rows = List(rowCount) { row -> states.map { cells[it.id to row] } },
            currentPlayerId = currentSeat?.takeIf { !it.removed }?.player?.id,
            currentRound = if (winnerId != null) max(1, rowCount) else (currentSeat?.turnsPlayed ?: 0) + 1,
            winnerId = winnerId,
        )
    }

    fun stats(game: Game): GameStats {
        val view = view(game)

        fun top(kind: TurnKind): PlayerCount? = view.states
            .map { state -> PlayerCount(state.id, view.records.count { it.playerId == state.id && it.kind == kind }) }
            .filter { it.count > 0 }
            .maxByOrNull { it.count }

        val winnerRaws = view.records.filter { it.playerId == view.winnerId }.map { it.raw }

        return GameStats(
            rounds = view.rows.size,
            durationMs = max(0L, (view.records.lastOrNull()?.at ?: game.createdAt) - game.createdAt),
            bestTurn = view.records
                .filter { it.kind != TurnKind.NO_OPEN && it.raw > 0 }
                .maxByOrNull { it.raw },
            winnerAverage = if (winnerRaws.isEmpty()) null else winnerRaws.average().roundToInt(),
            mostMisses = top(TurnKind.MISS),
            mostBounces = top(TurnKind.BOUNCE),
        )
    }
}
