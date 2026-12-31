package com.thoumar.cinqmille.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Player(
    val id: String,
    val name: String,
    val emoji: String,
    val colorIndex: Int,
)

@Serializable
data class Team(
    val id: String,
    val name: String,
    /** L'ordre des identifiants est l'ordre de jeu. */
    val playerIds: List<String>,
    val createdAt: Long,
    val lastPlayedAt: Long? = null,
    /** Dernier choix de mort subite de cette tablée. */
    val suddenDeath: Boolean = false,
)

@Serializable
data class Settings(val haptics: Boolean = true)

@Serializable
sealed interface GameEvent {
    @Serializable
    @SerialName("turn")
    data class Turn(val playerId: String, val raw: Int, val at: Long) : GameEvent

    @Serializable
    @SerialName("skip")
    data class Skip(val playerId: String) : GameEvent

    @Serializable
    @SerialName("remove")
    data class Remove(val playerId: String) : GameEvent

    @Serializable
    @SerialName("join")
    data class Join(val player: Player) : GameEvent
}

@Serializable
data class Game(
    val id: String,
    val createdAt: Long,
    val players: List<Player>,
    val firstPlayerId: String,
    /**
     * Figée au lancement : l'état est rejoué depuis le journal, la changer en cours
     * de route réécrirait les tours déjà joués.
     */
    val suddenDeath: Boolean = false,
    /** Journal chronologique, seule source de vérité. */
    val events: List<GameEvent> = emptyList(),
)

enum class TurnKind { SCORE, MISS, NO_OPEN, BOUNCE, WIN }

data class TurnOutcome(
    val total: Int,
    val opened: Boolean,
    val applied: Int,
    val kind: TurnKind,
)

/** Un joueur renvoyé en arrière parce qu'un autre est tombé sur son score. */
data class Knock(val playerId: String, val from: Int, val to: Int)

data class TurnRecord(
    val playerId: String,
    val row: Int,
    val raw: Int,
    val applied: Int,
    val totalAfter: Int,
    val kind: TurnKind,
    val at: Long,
    val knocked: List<Knock>,
)

data class PlayerState(
    val player: Player,
    val total: Int,
    val opened: Boolean,
    val removed: Boolean,
    val turnsPlayed: Int,
    /** Total après chaque tour de la partie, tous joueurs confondus. */
    val curve: List<Int>,
) {
    val id: String get() = player.id
}

data class GameView(
    val states: List<PlayerState>,
    val standings: List<PlayerState>,
    val records: List<TurnRecord>,
    val rows: List<List<TurnRecord?>>,
    val currentPlayerId: String?,
    val currentRound: Int,
    val winnerId: String?,
) {
    val current: PlayerState? get() = stateOf(currentPlayerId)
    val winner: PlayerState? get() = stateOf(winnerId)

    fun stateOf(id: String?): PlayerState? = states.firstOrNull { it.id == id }
}

data class PlayerCount(val playerId: String, val count: Int)

data class GameStats(
    val rounds: Int,
    val durationMs: Long,
    val bestTurn: TurnRecord?,
    val winnerAverage: Int?,
    val mostMisses: PlayerCount?,
    val mostBounces: PlayerCount?,
)
