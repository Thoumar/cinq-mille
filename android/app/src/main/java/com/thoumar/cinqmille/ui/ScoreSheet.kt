package com.thoumar.cinqmille.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.domain.GameView
import com.thoumar.cinqmille.domain.PlayerState
import com.thoumar.cinqmille.domain.TurnKind
import com.thoumar.cinqmille.domain.TurnRecord

private val ColumnWidth = 84.dp

/**
 * Le carnet, seule surface « papier » : une colonne par joueur, une ligne par tour.
 * L'en-tête, les totaux et les numéros de tour restent visibles au défilement.
 */
@Composable
fun ScoreSheet(view: GameView, modifier: Modifier = Modifier) {
    val horizontal = rememberScrollState()

    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.Paper)) {
        SheetRow("TOUR", 60.dp, horizontal) {
            view.states.forEach { state ->
                Cell(state) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.player.emoji, fontSize = 20.sp)
                        Text(
                            text = if (state.removed) "parti" else state.player.name,
                            color = Palette.Ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            view.rows.forEachIndexed { index, row ->
                HorizontalDivider(color = Palette.PaperLine)
                SheetRow("${index + 1}", 42.dp, horizontal) {
                    row.forEachIndexed { column, record ->
                        Cell(view.states[column]) { TurnCell(record) }
                    }
                }
            }
        }
        HorizontalDivider(color = Palette.InkSoft, thickness = 2.dp)
        SheetRow("TOTAL", 52.dp, horizontal) {
            view.states.forEach { state ->
                Cell(state) {
                    Text(state.total.points(), color = Palette.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun SheetRow(title: String, height: Dp, horizontal: ScrollState, cells: @Composable () -> Unit) {
    Row(Modifier.height(height), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(56.dp), contentAlignment = Alignment.Center) {
            Text(title, color = Palette.InkSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.horizontalScroll(horizontal)) { cells() }
    }
}

@Composable
private fun Cell(state: PlayerState, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.width(ColumnWidth).alpha(if (state.removed) 0.35f else 1f),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun TurnCell(record: TurnRecord?) {
    if (record == null) {
        Text("·", color = Palette.InkSoft.copy(alpha = 0.4f))
        return
    }
    val raw = record.raw.points()
    val (text, color) = when (record.kind) {
        TurnKind.NO_OPEN -> raw to Palette.InkSoft
        TurnKind.MISS -> "—" to Palette.InkSoft
        TurnKind.BOUNCE -> "$raw ↰" to Palette.InkBrick
        TurnKind.WIN -> "$raw 🏆" to Palette.Ink
        TurnKind.SCORE -> raw to Palette.Ink
    }
    Text(
        text = text,
        color = color,
        fontSize = 15.sp,
        fontWeight = if (record.kind == TurnKind.WIN) FontWeight.Black else FontWeight.Normal,
        textDecoration = if (record.kind == TurnKind.NO_OPEN) TextDecoration.LineThrough else null,
    )
}
