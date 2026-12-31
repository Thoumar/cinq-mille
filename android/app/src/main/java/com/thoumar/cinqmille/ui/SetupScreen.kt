package com.thoumar.cinqmille.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thoumar.cinqmille.GameViewModel
import com.thoumar.cinqmille.domain.Player
import com.thoumar.cinqmille.domain.Team

@Composable
fun SetupScreen(model: GameViewModel) {
    val hapticView = LocalView.current
    var selectedId by remember { mutableStateOf<String?>(null) }
    var edited by remember { mutableStateOf<Team?>(null) }
    var isEditing by remember { mutableStateOf(false) }

    val current = model.teams.firstOrNull { it.id == selectedId } ?: model.teams.firstOrNull()
    val players = current?.let(model::playersOf).orEmpty()
    val edit = { team: Team ->
        edited = team
        isEditing = true
    }

    GlassScaffold(
        content = {
            Text(
                text = "5000",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .systemBarsPadding()
                    .padding(top = 48.dp),
                color = Palette.Brass,
                fontSize = 84.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif,
            )
        },
        overlay = {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(vertical = 16.dp)) {
                Spacer(Modifier.weight(1.4f))

                SectionLabel(
                    text = if (current == null) "Aucune équipe" else "Avec qui joues-tu ?",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    model.teams.forEach { team ->
                        key(team.id) {
                            TeamCard(team, model.playersOf(team), isCurrent = team.id == current?.id) {
                                hapticView.play(Cue.TAP, model.settings.haptics)
                                selectedId = team.id
                            }
                        }
                    }
                    NewTeamCard { edit(model.newTeam()) }
                }

                if (current == null) {
                    Text(
                        text = "Crée une équipe pour ta tablée : elle sera là aux prochaines parties.",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                        color = Palette.CreamDim,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Lineup(players)
                    TextButton(
                        onClick = { edit(current) },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Modifier l’équipe", color = Palette.CreamDim, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (current != null) {
                        SwitchRow(
                            label = "Mort subite",
                            hint = if (current.suddenDeath) {
                                "Score pris par un autre : retour à zéro."
                            } else {
                                "Score pris par un autre : retour au score précédent."
                            },
                            checked = current.suddenDeath,
                            modifier = Modifier.liquidGlass(),
                        ) {
                            hapticView.play(Cue.TAP, model.settings.haptics)
                            model.saveTeam(current.copy(suddenDeath = it))
                        }
                    }
                    PrimaryButton(
                        text = if (players.size >= 2) {
                            "C’est parti · ${players.size.counted("joueur")}"
                        } else {
                            "Une équipe de 2 joueurs minimum"
                        },
                        enabled = players.size >= 2,
                    ) {
                        current?.let { model.start(it) }
                    }
                }
            }

            GlassSheet(visible = isEditing, onDismiss = { isEditing = false }) {
                edited?.let { team ->
                    key(team.id) {
                        TeamForm(model, team) { savedId ->
                            selectedId = savedId
                            isEditing = false
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun TeamCard(team: Team, members: List<Player>, isCurrent: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .pressable(onClick = onClick)
            .liquidGlass(tint = if (isCurrent) Palette.Brass.copy(alpha = 0.32f) else Color.Transparent)
            .size(width = 160.dp, height = 112.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(team.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = if (members.isEmpty()) "vide" else members.take(5).joinToString("") { it.emoji },
            fontSize = 20.sp,
            maxLines = 1,
        )
        Text(members.size.counted("joueur"), color = Palette.CreamDim, fontSize = 12.sp)
    }
}

@Composable
private fun NewTeamCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .pressable(onClick = onClick)
            .liquidGlass()
            .size(width = 160.dp, height = 112.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("+", color = Palette.CreamDim, fontSize = 26.sp)
        Text("Nouvelle équipe", color = Palette.CreamDim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Lineup(players: List<Player>) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        players.forEachIndexed { index, player ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RankBadge(index + 1, Palette.of(player))
                Text("${player.emoji} ${player.name}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RankBadge(rank: Int, color: Color) {
    Box(Modifier.size(22.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text("$rank", color = Palette.Felt950, fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

/** Création et modification d'une équipe : nom, membres, ordre de passage. */
@Composable
private fun TeamForm(model: GameViewModel, team: Team, onDone: (String?) -> Unit) {
    var name by remember { mutableStateOf(team.name) }
    var picked by remember { mutableStateOf(team.playerIds) }
    var isAdding by remember { mutableStateOf(model.roster.isEmpty()) }
    var isManaging by remember { mutableStateOf(false) }
    var isConfirmingDelete by remember { mutableStateOf(false) }

    val isExisting = model.isSaved(team)
    val members = picked.filter { id -> model.roster.any { it.id == id } }

    SheetTitle(if (isExisting) "Modifier l’équipe" else "Nouvelle équipe")
    OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(24) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Nom de l’équipe") },
        placeholder = { Text("Le chalet") },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel(
            text = if (isManaging) "Touche un joueur pour le supprimer" else "Membres, dans l’ordre de passage",
            modifier = Modifier.weight(1f),
        )
        if (model.roster.isNotEmpty()) {
            TextButton(onClick = { isManaging = !isManaging }) {
                Text(if (isManaging) "Terminé" else "Gérer", color = Palette.CreamDim)
            }
        }
    }
    model.roster.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { player ->
                PlayerTile(
                    player = player,
                    rank = members.indexOf(player.id).takeIf { it >= 0 && !isManaging },
                    isManaging = isManaging,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isManaging) {
                        model.deletePlayer(player.id)
                    } else {
                        picked = if (player.id in members) members - player.id else members + player.id
                    }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    if (isAdding) {
        NewPlayerForm(model) { player ->
            picked = members + player.id
            isAdding = false
        }
    } else {
        SoftButton("+ Nouveau joueur", Modifier.fillMaxWidth()) { isAdding = true }
    }

    PrimaryButton(
        text = when {
            members.size < 2 -> "Choisis au moins 2 joueurs"
            name.isBlank() -> "Donne un nom à l’équipe"
            else -> "Enregistrer ${name.trim()}"
        },
        enabled = members.size >= 2 && name.isNotBlank(),
    ) {
        model.saveTeam(team.copy(name = name.trim(), playerIds = members))
        onDone(team.id)
    }

    if (isExisting) {
        SoftButton(
            text = if (isConfirmingDelete) "Confirmer la suppression" else "Supprimer l’équipe",
            modifier = Modifier.fillMaxWidth(),
            color = Palette.Brick,
        ) {
            if (isConfirmingDelete) {
                model.deleteTeam(team.id)
                onDone(null)
            } else {
                isConfirmingDelete = true
            }
        }
    }
}

@Composable
private fun PlayerTile(
    player: Player,
    rank: Int?,
    isManaging: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val fill = when {
        isManaging -> Palette.Brick.copy(alpha = 0.16f)
        rank != null -> Palette.Brass.copy(alpha = 0.26f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    Box(
        modifier = modifier
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(fill)
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(player.emoji, fontSize = 26.sp)
            Text(
                text = player.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (rank != null) {
            Box(Modifier.align(Alignment.TopEnd)) { RankBadge(rank + 1, Palette.of(player)) }
        }
    }
}

@Composable
private fun NewPlayerForm(model: GameViewModel, onCreated: (Player) -> Unit) {
    val taken = model.roster.map { it.emoji }.toSet()
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(EmojiChoices.firstOrNull { it !in taken } ?: EmojiChoices.first()) }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(20) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Prénom") },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
    )
    EmojiChoices.chunked(6).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { candidate ->
                val isTaken = candidate in taken
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (isTaken) 0.2f else 1f)
                        .pressable(enabled = !isTaken) { emoji = candidate }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (candidate == emoji) Palette.Brass.copy(alpha = 0.35f) else Color.Transparent,
                        )
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(candidate, fontSize = 24.sp)
                }
            }
        }
    }
    SoftButton("Ajouter $emoji", Modifier.fillMaxWidth(), color = Palette.BrassBright) {
        if (name.isNotBlank()) onCreated(model.createPlayer(name, emoji))
    }
}
