package com.thoumar.cinqmille.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.domain.Engine
import com.thoumar.cinqmille.domain.PlayerState
import com.thoumar.cinqmille.domain.Rules
import com.thoumar.cinqmille.domain.TurnKind

private const val BACKSPACE = "⌫"
private val Keys = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("00", "0", BACKSPACE),
)

/** Saisie du tour, avec l'aperçu du résultat avant validation. */
@Composable
fun ScoreEntry(state: PlayerState, onTap: () -> Unit, onSubmit: (Int) -> Unit) {
    var buffer by remember { mutableStateOf("") }
    val value = buffer.toIntOrNull() ?: 0
    val rejection = if (buffer.isEmpty()) null else Rules.rejection(value)

    fun update(next: String) {
        onTap()
        val number = next.toIntOrNull() ?: return
        if (number <= Rules.MAX_SCORE_INPUT) buffer = number.toString()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionLabel("Score du tour")
        Text(
            text = "${state.player.emoji} ${state.player.name} · ${state.total.points()} pts",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = value.points(),
            color = if (buffer.isEmpty()) Palette.CreamDim.copy(alpha = 0.5f) else Palette.Cream,
            fontSize = 62.sp,
            fontWeight = FontWeight.Black,
        )
        Preview(state, value, buffer.isEmpty(), rejection)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 100, 500, 1000).forEach { amount ->
                SoftButton("+$amount", Modifier.weight(1f), color = Palette.CreamDim, minHeight = 46.dp) {
                    update((value + amount).toString())
                }
            }
        }
        Keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    SoftButton(key, Modifier.weight(1f), minHeight = 58.dp) {
                        if (key == BACKSPACE) {
                            onTap()
                            buffer = buffer.dropLast(1)
                        } else {
                            update(buffer + key)
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftButton("Raté", Modifier.weight(1f), color = Palette.Brick, minHeight = 60.dp) { onSubmit(0) }
            PrimaryButton(
                text = "Valider",
                modifier = Modifier.weight(1.6f),
                enabled = buffer.isNotEmpty() && rejection == null,
            ) {
                onSubmit(value)
            }
        }
    }
}

@Composable
private fun Preview(state: PlayerState, value: Int, isEmpty: Boolean, rejection: String?) {
    val outcome = Engine.resolveTurn(state.total, state.opened, value)
    val (text, color) = when {
        isEmpty -> "multiple de 50 · ou « Raté » pour un tour à zéro" to Palette.CreamDim
        rejection != null -> rejection to Palette.Brick
        else -> when (outcome.kind) {
            TurnKind.WIN -> "nouveau total ${Rules.GOAL.points()} 🏆 victoire" to Palette.Brass
            TurnKind.BOUNCE -> {
                val surplus = state.total + value - Rules.GOAL
                "nouveau total ${outcome.total.points()} · rebond, surplus ${surplus.points()}" to Palette.Brass
            }
            TurnKind.NO_OPEN ->
                "sous les ${Rules.OPENING_THRESHOLD} : le compteur reste à ${state.total.points()}" to Palette.Brick
            TurnKind.MISS -> "tour à zéro · le total reste à ${state.total.points()}" to Color.Unspecified
            TurnKind.SCORE -> "nouveau total ${outcome.total.points()}" to Color.Unspecified
        }
    }
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
}
