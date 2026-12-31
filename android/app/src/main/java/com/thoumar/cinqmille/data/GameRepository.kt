package com.thoumar.cinqmille.data

import android.content.Context
import androidx.core.content.edit
import com.thoumar.cinqmille.domain.Game
import com.thoumar.cinqmille.domain.Player
import com.thoumar.cinqmille.domain.Settings
import com.thoumar.cinqmille.domain.Team
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Stockage local. Une lecture inexploitable rend la valeur par défaut : l'app repart
 * proprement au lieu de planter au démarrage.
 */
class GameRepository(context: Context) {
    private val prefs = context.getSharedPreferences("cinq-mille", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var roster: List<Player>
        get() = load<List<Player>>("roster") ?: emptyList()
        set(value) = save("roster", value)

    var teams: List<Team>
        get() = load<List<Team>>("teams") ?: emptyList()
        set(value) = save("teams", value)

    var settings: Settings
        get() = load<Settings>("settings") ?: Settings()
        set(value) = save("settings", value)

    var game: Game?
        get() = load<Game>("game")
        set(value) = if (value == null) prefs.edit { remove("game") } else save("game", value)

    private inline fun <reified T> load(key: String): T? =
        prefs.getString(key, null)?.let { raw ->
            runCatching { json.decodeFromString<T>(raw) }.getOrNull()
        }

    private inline fun <reified T> save(key: String, value: T) {
        val raw = json.encodeToString(value)
        prefs.edit { putString(key, raw) }
    }
}
