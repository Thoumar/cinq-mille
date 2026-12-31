package com.thoumar.cinqmille.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.domain.PlayerState
import com.thoumar.cinqmille.domain.Rules

/**
 * Un point par tour de la partie, tous joueurs confondus : un recul se voit à
 * l'instant où il se produit.
 */
@Composable
fun ProgressChart(states: List<PlayerState>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.fillMaxWidth().height(190.dp)) {
            val inset = 6.dp.toPx()
            val lastStep = (states.maxOfOrNull { it.curve.size } ?: 0).coerceAtLeast(2) - 1

            fun point(step: Int, total: Int) = Offset(
                x = inset + (size.width - 2 * inset) * step / lastStep,
                y = size.height - inset - (size.height - 2 * inset) * total / Rules.GOAL,
            )

            for (quarter in 0..4) {
                val y = point(0, Rules.GOAL * quarter / 4).y
                drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            states.forEach { state ->
                val color = Palette.of(state.player)
                val path = Path()
                state.curve.forEachIndexed { step, total ->
                    val (x, y) = point(step, total)
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color, 4.dp.toPx(), point(state.curve.lastIndex, state.curve.last()))
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            states.forEach { state ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(Palette.of(state.player), CircleShape))
                    Text("${state.player.emoji} ${state.player.name}", color = Palette.CreamDim, fontSize = 12.sp)
                }
            }
        }
    }
}
