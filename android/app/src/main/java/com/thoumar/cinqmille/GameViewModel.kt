package com.thoumar.cinqmille

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.thoumar.cinqmille.data.GameRepository
import com.thoumar.cinqmille.domain.Engine
import com.thoumar.cinqmille.domain.Game
import com.thoumar.cinqmille.domain.GameEvent
import com.thoumar.cinqmille.domain.GameView
import com.thoumar.cinqmille.domain.Player
import com.thoumar.cinqmille.domain.Rules
import com.thoumar.cinqmille.domain.Settings
import com.thoumar.cinqmille.domain.Team
import com.thoumar.cinqmille.domain.TurnRecord
import java.util.UUID

enum class Phase { SETUP, DRAWING, PLAYING, FINISHED }

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)

    var roster by mutableStateOf(repository.roster)
        private set
    var settings by mutableStateOf(repository.settings)
        private set
    var game by mutableStateOf(repository.game)
        private set
    private var allTeams by mutableStateOf(repository.teams)
    private var isDrawing by mutableStateOf(false)

    val view: GameView? by derivedStateOf { game?.let(Engine::view) }

    /** La dernière équipe jouée en tête. */
    val teams: List<Team> by derivedStateOf {
        allTeams.sortedWith(
            compareByDescending<Team> { it.lastPlayedAt ?: 0L }.thenByDescending { it.createdAt },
        )
    }

    val phase: Phase by derivedStateOf {
        val current = view
        when {
            current == null -> Phase.SETUP
            isDrawing -> Phase.DRAWING
            current.winnerId != null -> Phase.FINISHED
            else -> Phase.PLAYING
        }
    }

    val undoLabel: String?
        get() = when (game?.events?.lastOrNull()) {
            is GameEvent.Turn -> "le dernier score"
            is GameEvent.Skip -> "le tour passé"
            is GameEvent.Remove -> "le retrait du joueur"
            is GameEvent.Join -> "l’ajout du joueur"
            null -> null
        }

    fun playersOf(team: Team): List<Player> =
        team.playerIds.mapNotNull { id -> roster.firstOrNull { it.id == id } }

    fun createPlayer(name: String, emoji: String): Player {
        val player = Player(newId(), name.trim(), emoji, roster.size)
        updateRoster(roster + player)
        return player
    }

    fun deletePlayer(id: String) = updateRoster(roster.filter { it.id != id })

    fun newTeam() = Team(newId(), "", emptyList(), now())

    fun isSaved(team: Team) = allTeams.any { it.id == team.id }

    fun saveTeam(team: Team) = updateTeams(
        if (isSaved(team)) allTeams.map { if (it.id == team.id) team else it } else allTeams + team,
    )

    fun deleteTeam(id: String) = updateTeams(allTeams.filter { it.id != id })

    fun setHaptics(enabled: Boolean) {
        settings = Settings(haptics = enabled)
        repository.settings = settings
    }

    fun start(team: Team) {
        start(playersOf(team), team.suddenDeath)
        saveTeam(team.copy(lastPlayedAt = now()))
    }

    fun rematch() {
        val finished = game ?: return
        val players = view?.states.orEmpty().filter { !it.removed }.map { it.player }
        start(players, finished.suddenDeath)
    }

    private fun start(players: List<Player>, suddenDeath: Boolean) {
        if (players.size < 2) return
        isDrawing = true
        updateGame(Game(newId(), now(), players, players.random().id, suddenDeath))
    }

    fun finishDrawing() {
        isDrawing = false
    }

    /** Enregistre un tour et renvoie sa ligne, pour la mise en scène des reculs. */
    fun submit(raw: Int): TurnRecord? {
        val current = view?.takeIf { it.winnerId == null }?.currentPlayerId ?: return null
        if (Rules.rejection(raw) != null) return null
        append(GameEvent.Turn(current, raw, now()))
        return view?.records?.lastOrNull()
    }

    fun skipCurrent() {
        view?.currentPlayerId?.let { append(GameEvent.Skip(it)) }
    }

    fun remove(playerId: String) = append(GameEvent.Remove(playerId))

    fun join(player: Player) = append(GameEvent.Join(player))

    fun undo() {
        game?.let { updateGame(it.copy(events = it.events.dropLast(1))) }
    }

    fun abandon() {
        isDrawing = false
        updateGame(null)
    }

    private fun append(event: GameEvent) {
        game?.let { updateGame(it.copy(events = it.events + event)) }
    }

    private fun updateGame(next: Game?) {
        game = next
        repository.game = next
    }

    private fun updateRoster(next: List<Player>) {
        roster = next
        repository.roster = next
    }

    private fun updateTeams(next: List<Team>) {
        allTeams = next
        repository.teams = next
    }

    private fun newId() = UUID.randomUUID().toString()

    private fun now() = System.currentTimeMillis()
}
