package com.thoumar.cinqmille.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.GameViewModel
import com.thoumar.cinqmille.domain.Player
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Révèle le premier joueur, déjà tiré à la création de la partie. */
@Composable
fun FirstPlayerDrawScreen(model: GameViewModel) {
    val game = model.game ?: return
    val hapticView = LocalView.current
    val winnerIndex = game.players.indexOfFirst { it.id == game.firstPlayerId }.coerceAtLeast(0)
    val winner = game.players[winnerIndex]
    val step = 360f / game.players.size
    val angle = remember { Animatable(0f) }
    var isSettled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        angle.animateTo(3 * 360f + winnerIndex * step, tween(2200, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        isSettled = true
    }
    LaunchedEffect(isSettled) {
        if (!isSettled) return@LaunchedEffect
        hapticView.play(Cue.VALIDATE, model.settings.haptics)
        delay(1400)
        model.finishDrawing()
    }

    GlassScaffold(
        content = {},
        overlay = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { if (isSettled) model.finishDrawing() else isSettled = true }
                    },
                verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SectionLabel(if (isSettled) "commence la partie" else "qui commence ?")

                Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(234.dp).liquidGlass(cornerRadius = 117.dp))
                    Box(
                        Modifier
                            .rotate(angle.value)
                            .offset(y = (-54).dp)
                            .size(width = 4.dp, height = 108.dp)
                            .alpha(if (isSettled) 0.35f else 1f)
                            .background(
                                Brush.verticalGradient(listOf(Palette.BrassBright, Color.Transparent)),
                                CircleShape,
                            ),
                    )
                    game.players.forEachIndexed { index, player ->
                        PlayerDisc(player, index * step, isSettled, isWinner = isSettled && index == winnerIndex)
                    }
                }

                Box(Modifier.height(60.dp), contentAlignment = Alignment.Center) {
                    if (isSettled) {
                        Text(
                            text = winner.name,
                            color = Palette.of(winner),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Serif,
                        )
                    } else {
                        Text("touche pour arrêter le tirage", color = Palette.CreamDim, fontSize = 13.sp)
                    }
                }
            }
        },
    )
}

@Composable
private fun PlayerDisc(player: Player, degrees: Float, isSettled: Boolean, isWinner: Boolean) {
    val scale by animateFloatAsState(if (isWinner) 1.32f else 1f, label = "scale")
    val alpha by animateFloatAsState(if (isSettled && !isWinner) 0.26f else 1f, label = "alpha")
    val radians = Math.toRadians(degrees - 90.0)

    Box(
        modifier = Modifier
            .offset(x = (123 * cos(radians)).dp, y = (123 * sin(radians)).dp)
            .scale(scale)
            .alpha(alpha)
            .size(56.dp)
            .background(Palette.Felt800, CircleShape)
            .border(2.dp, if (isWinner) Palette.of(player) else Palette.Felt600, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(player.emoji, fontSize = 26.sp)
    }
}
