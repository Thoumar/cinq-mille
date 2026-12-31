package com.thoumar.cinqmille.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.GameViewModel
import com.thoumar.cinqmille.domain.Engine
import com.thoumar.cinqmille.domain.Rules

@Composable
fun VictoryScreen(model: GameViewModel) {
    val game = model.game ?: return
    val view = model.view ?: return
    val winner = view.winner ?: return
    val stats = remember(game) { Engine.stats(game) }
    var isSheetOpen by remember { mutableStateOf(false) }

    fun who(id: String?): String =
        view.stateOf(id)?.player?.let { "${it.emoji} ${it.name}" } ?: "personne"

    GlassScaffold(
        content = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 220.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🏆", fontSize = 48.sp)
                Text(winner.player.emoji, fontSize = 60.sp)
                Text(
                    text = "${winner.player.name} gagne",
                    color = Palette.of(winner.player),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif,
                )
                Text(
                    text = "${Rules.GOAL.points()} pile · ${stats.rounds.counted("tour")} · ${stats.durationMs.gameDuration()}",
                    color = Palette.CreamDim,
                    fontSize = 13.sp,
                )

                ProgressChart(view.states, Modifier.padding(vertical = 12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("Meilleur tour", stats.bestTurn?.raw?.points() ?: "—", who(stats.bestTurn?.playerId), Modifier.weight(1f))
                    Stat("Moyenne / tour", stats.winnerAverage?.points() ?: "—", who(winner.id), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("Tours ratés", "${stats.mostMisses?.count ?: 0}", who(stats.mostMisses?.playerId), Modifier.weight(1f))
                    Stat("Rebonds", "${stats.mostBounces?.count ?: 0}", who(stats.mostBounces?.playerId), Modifier.weight(1f))
                }

                SoftButton("Revoir le carnet", Modifier.fillMaxWidth()) { isSheetOpen = true }
                TextButton(onClick = model::undo) {
                    Text("Ce n’était pas ça — annuler le dernier score", color = Palette.CreamDim)
                }
            }
        },
        overlay = {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PrimaryButton("Revanche · mêmes joueurs", onClick = model::rematch)
                Text(
                    text = "Nouvelle partie",
                    modifier = Modifier
                        .pressable(onClick = model::abandon)
                        .liquidGlass(cornerRadius = 26.dp)
                        .padding(horizontal = 28.dp, vertical = 15.dp),
                    fontWeight = FontWeight.Bold,
                )
            }
            GlassSheet(visible = isSheetOpen, onDismiss = { isSheetOpen = false }) {
                SheetTitle("Le carnet")
                ScoreSheet(view, Modifier.heightIn(max = 440.dp))
            }
        },
    )
}

@Composable
private fun Stat(label: String, value: String, who: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(Palette.Felt800.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SectionLabel(label)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(who, color = Palette.CreamDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
