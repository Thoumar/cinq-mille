package com.thoumar.cinqmille.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.GameViewModel
import com.thoumar.cinqmille.domain.GameView
import com.thoumar.cinqmille.domain.PlayerState
import com.thoumar.cinqmille.domain.Rules
import com.thoumar.cinqmille.domain.TurnKind
import com.thoumar.cinqmille.domain.TurnRecord
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class GameSheet { ENTRY, CHART, SETTINGS, ADD_PLAYER, PLAYER }

@Composable
fun GameScreen(model: GameViewModel) {
    val game = model.game ?: return
    val view = model.view ?: return
    val hapticView = LocalView.current

    var sheet by remember { mutableStateOf<GameSheet?>(null) }
    var pickedId by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var knock by remember { mutableStateOf<TurnRecord?>(null) }
    var isSheetOpen by remember { mutableStateOf(false) }

    val close = { sheet = null }
    val submit = { raw: Int ->
        sheet = null
        model.submit(raw)?.let { record ->
            hapticView.play(cueFor(record), model.settings.haptics)
            toast = if (record.kind == TurnKind.NO_OPEN) {
                "sous les ${Rules.OPENING_THRESHOLD} : compteur inchangé"
            } else {
                "${raw.points()} enregistré"
            }
            if (record.knocked.isNotEmpty()) knock = record
        }
        Unit
    }

    LaunchedEffect(toast, view.records.size) {
        if (toast != null) {
            delay(5_000)
            toast = null
        }
    }

    GlassScaffold(
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 84.dp, bottom = 260.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(view.standings, key = { it.id }) { state ->
                    ScoreRow(state, state.id == view.currentPlayerId, Modifier.animateItem()) {
                        pickedId = state.id
                        sheet = GameSheet.PLAYER
                    }
                }
            }
        },
        overlay = {
            TopBar(view, game.suddenDeath, onChart = { sheet = GameSheet.CHART }, onSettings = { sheet = GameSheet.SETTINGS })
            BottomBar(
                view = view,
                toast = toast.takeIf { model.undoLabel != null },
                onUndo = {
                    model.undo()
                    toast = null
                },
                onEntry = {
                    hapticView.play(Cue.TAP, model.settings.haptics)
                    sheet = GameSheet.ENTRY
                },
                onScoreSheet = { isSheetOpen = true },
            )

            GlassSheet(visible = sheet == GameSheet.ENTRY, onDismiss = close) {
                view.current?.let { state ->
                    key(view.records.size) {
                        ScoreEntry(
                            state = state,
                            onTap = { hapticView.play(Cue.TAP, model.settings.haptics) },
                            onSubmit = submit,
                        )
                    }
                }
            }
            GlassSheet(visible = sheet == GameSheet.CHART, onDismiss = close) {
                SheetTitle("Progression")
                ProgressChart(view.states)
            }
            GlassSheet(visible = sheet == GameSheet.SETTINGS, onDismiss = close) {
                GameSettings(model, onAddPlayer = { sheet = GameSheet.ADD_PLAYER }, onDone = close)
            }
            GlassSheet(visible = sheet == GameSheet.ADD_PLAYER, onDismiss = close) {
                AddPlayer(model, view, onDone = close)
            }
            GlassSheet(visible = sheet == GameSheet.PLAYER, onDismiss = close) {
                view.stateOf(pickedId)?.let { state ->
                    PlayerActions(model, state, isCurrent = state.id == view.currentPlayerId, onDone = close)
                }
            }

            AnimatedVisibility(visible = isSheetOpen, enter = fadeIn(), exit = fadeOut()) {
                ScoreSheetPage(view) { isSheetOpen = false }
            }

            knock?.let { record ->
                KnockOverlay(record, view, game.suddenDeath) { knock = null }
            }
        },
    )
}

private fun cueFor(record: TurnRecord): Cue = when {
    record.kind == TurnKind.WIN -> Cue.WIN
    record.knocked.isNotEmpty() || record.kind == TurnKind.BOUNCE -> Cue.BOUNCE
    record.kind == TurnKind.SCORE -> Cue.VALIDATE
    else -> Cue.MISS
}

@Composable
private fun BoxScope.TopBar(
    view: GameView,
    suddenDeath: Boolean,
    onChart: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 30.dp)
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Tour ${view.currentRound}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.weight(1f)) {
            if (suddenDeath) {
                Text(
                    text = "MORT SUBITE",
                    modifier = Modifier
                        .background(Palette.Brick.copy(alpha = 0.16f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    color = Palette.Brick,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
            }
        }
        TextButton(onClick = onChart) { Text("Courbe", color = Palette.Cream) }
        TextButton(onClick = onSettings) { Text("Réglages", color = Palette.Cream) }
    }
}

@Composable
private fun BoxScope.BottomBar(
    view: GameView,
    toast: String?,
    onUndo: () -> Unit,
    onEntry: () -> Unit,
    onScoreSheet: () -> Unit,
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(16.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (toast != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 24.dp)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(toast, Modifier.weight(1f), color = Palette.CreamDim, fontSize = 13.sp)
                TextButton(onClick = onUndo) {
                    Text("↶ Annuler", color = Palette.BrassBright, fontWeight = FontWeight.Black)
                }
            }
        }

        val current = view.current
        if (current != null) {
            PrimaryButton("${current.player.emoji}  ${current.player.name} — saisir", onClick = onEntry)
        } else {
            Text("Plus aucun joueur en partie.", color = Palette.CreamDim)
        }

        Box(
            Modifier
                .pressable(onClick = onScoreSheet)
                .liquidGlass(cornerRadius = 24.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = if (view.rows.isEmpty()) "Le carnet" else "Le carnet · ${view.rows.size.counted("tour")}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ScoreRow(state: PlayerState, isCurrent: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val progress by animateFloatAsState(state.total / Rules.GOAL.toFloat(), tween(500), label = "progress")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .clip(shape)
            .background(if (isCurrent) Palette.Brass.copy(alpha = 0.14f) else Palette.Felt800.copy(alpha = 0.75f))
            .border(1.dp, if (isCurrent) Palette.Brass else Color.Transparent, shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(state.player.emoji, fontSize = 26.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.player.name,
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCurrent) Text("À TOI", color = Palette.Brass, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Text(
                text = if (state.opened) {
                    "reste ${(Rules.GOAL - state.total).points()}"
                } else {
                    "compteur non ouvert · ${Rules.OPENING_THRESHOLD} requis"
                },
                color = Palette.CreamDim,
                fontSize = 12.sp,
            )
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Palette.Felt950.copy(alpha = 0.7f), CircleShape),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(Palette.of(state.player), CircleShape),
                )
            }
        }
        Text(state.total.points(), fontSize = 22.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun GameSettings(model: GameViewModel, onAddPlayer: () -> Unit, onDone: () -> Unit) {
    var isConfirming by remember { mutableStateOf(false) }

    SheetTitle("Réglages")
    model.undoLabel?.let { label ->
        SoftButton("↶ Annuler $label", Modifier.fillMaxWidth()) {
            model.undo()
            onDone()
        }
    }
    SoftButton("+ Ajouter un joueur", Modifier.fillMaxWidth(), onClick = onAddPlayer)
    SwitchRow("Vibration", checked = model.settings.haptics, onChange = model::setHaptics)
    Text(
        text = if (model.game?.suddenDeath == true) {
            "Mort subite activée. Elle se choisit avant de lancer la partie."
        } else {
            "Mort subite désactivée. Elle se choisit avant de lancer la partie."
        },
        color = Palette.CreamDim,
        fontSize = 12.sp,
    )
    SoftButton(
        text = if (isConfirming) "Confirmer : la partie sera effacée" else "Abandonner la partie",
        modifier = Modifier.fillMaxWidth(),
        color = Palette.Brick,
    ) {
        if (isConfirming) model.abandon() else isConfirming = true
    }
}

@Composable
private fun AddPlayer(model: GameViewModel, view: GameView, onDone: () -> Unit) {
    val outsiders = model.roster.filter { view.stateOf(it.id) == null }

    SheetTitle("Ajouter un joueur")
    Text(
        text = if (outsiders.isEmpty()) {
            "Tout le roster est déjà dans la partie."
        } else {
            "Il entre à 0 point, compteur non ouvert, et joue en fin de tour."
        },
        color = Palette.CreamDim,
        fontSize = 13.sp,
    )
    outsiders.forEach { player ->
        SoftButton("${player.emoji}  ${player.name}", Modifier.fillMaxWidth()) {
            model.join(player)
            onDone()
        }
    }
}

@Composable
private fun PlayerActions(model: GameViewModel, state: PlayerState, isCurrent: Boolean, onDone: () -> Unit) {
    SheetTitle("${state.player.emoji} ${state.player.name}")
    Text(
        text = "${state.total.points()} pts" + if (state.opened) "" else " · compteur non ouvert",
        color = Palette.of(state.player),
        fontSize = 14.sp,
    )
    if (isCurrent) {
        SoftButton("Passer son tour", Modifier.fillMaxWidth()) {
            model.skipCurrent()
            onDone()
        }
    }
    SoftButton("Le retirer de la partie", Modifier.fillMaxWidth(), color = Palette.Brick) {
        model.remove(state.id)
        onDone()
    }
    Text("Ses tours déjà joués restent au carnet.", color = Palette.CreamDim, fontSize = 12.sp)
}

@Composable
private fun ScoreSheetPage(view: GameView, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .felt()
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SheetTitle("Le carnet") }
            TextButton(onClick = onClose) { Text("Fermer", color = Palette.Cream) }
        }
        ScoreSheet(view, Modifier.weight(1f, fill = false))
        Text(
            text = "Un score barré est un tour sous les ${Rules.OPENING_THRESHOLD} avant ouverture : il ne compte pas. " +
                "Un « ↰ » signale un rebond au-dessus de ${Rules.GOAL.points()}.",
            color = Palette.CreamDim,
            fontSize = 12.sp,
        )
    }
}

/** Annonce le recul, ou le retour à zéro, d'un joueur dont le score vient d'être pris. */
@Composable
private fun KnockOverlay(record: TurnRecord, view: GameView, suddenDeath: Boolean, onDismiss: () -> Unit) {
    val fall = remember(record) { Animatable(0f) }
    LaunchedEffect(record) {
        delay(300)
        fall.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        delay(2_000)
        onDismiss()
    }
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Felt950.copy(alpha = 0.6f))
            .pointerInput(onDismiss) { detectTapGestures { onDismiss() } }
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    cornerRadius = 34.dp,
                    tint = if (suddenDeath) Palette.Brick.copy(alpha = 0.18f) else Palette.Felt800.copy(alpha = 0.4f),
                )
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (suddenDeath) "MORT SUBITE" else "SCORE DÉJÀ PRIS",
                color = if (suddenDeath) Palette.Brick else Palette.Brass,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.4.sp,
            )
            view.stateOf(record.playerId)?.let { shooter ->
                Text(
                    text = "${shooter.player.emoji} ${shooter.player.name} tombe pile sur ${record.totalAfter.points()}",
                    textAlign = TextAlign.Center,
                )
            }
            record.knocked.forEach { knock ->
                val victim = view.stateOf(knock.playerId) ?: return@forEach
                val falling = knock.from + (knock.to - knock.from) * fall.value
                val shown = (falling / Rules.SCORE_STEP).roundToInt() * Rules.SCORE_STEP

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${victim.player.emoji} ${victim.player.name} " +
                            if (suddenDeath) "repart à zéro" else "recule",
                        color = Palette.of(victim.player),
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = knock.from.points(),
                            color = Palette.CreamDim,
                            textDecoration = TextDecoration.LineThrough,
                        )
                        Text("↓", color = Palette.CreamDim)
                        Text(shown.points(), color = Palette.Brick, fontSize = 44.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text("touche pour continuer", color = Palette.CreamDim, fontSize = 12.sp)
        }
    }
}
