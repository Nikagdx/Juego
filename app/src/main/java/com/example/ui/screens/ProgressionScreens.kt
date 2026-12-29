package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BotDifficulty
import com.example.data.model.BrTeamSize
import com.example.data.model.CustomRoomConfig
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameMode
import com.example.data.model.MapId
import com.example.data.model.UserProfile
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold

@Composable
fun PrivateRoomScreen(
    config: CustomRoomConfig,
    onConfigChange: (CustomRoomConfig) -> Unit,
    onLaunchRoom: (CustomRoomConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("private_room_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
                }
                Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = WarmGold)
                Column {
                    Text("SALAS PRIVADAS PERSONALIZADAS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = NeonCyan)
                    Text("Sala Privada Local · Bots IA (sin jugadores externos)", fontSize = 9.5.sp, color = TextSecondary)
                }
            }
            Button(
                onClick = { onLaunchRoom(config) },
                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack),
                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                modifier = Modifier.height(48.dp).testTag("private_room_start_button")
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("INICIAR SALA", fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Map, Mode, Team, Room Name
            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = config.roomName,
                        onValueChange = { onConfigChange(config.copy(roomName = it.take(28))) },
                        label = { Text("Nombre de la Sala") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("private_room_name_input")
                    )

                    Text("MAPA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MapId.entries.forEach { m ->
                            RoomChoiceChip(m.label, config.mapId == m, NeonCyan) {
                                onConfigChange(config.copy(mapId = m))
                            }
                        }
                    }

                    Text("MODO DE COMBATE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ElectricViolet)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(GameMode.CUSTOM, GameMode.CLASSIC, GameMode.BATTLE_ROYALE, GameMode.DUEL_1V1).forEach { mode ->
                            RoomChoiceChip(mode.shortLabel, config.mode == mode, ElectricViolet) {
                                onConfigChange(config.copy(mode = mode))
                            }
                        }
                    }

                    Text("TAMAÑO DE EQUIPO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WarmGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrTeamSize.entries.forEach { ts ->
                            RoomChoiceChip(ts.label, config.teamSize == ts, WarmGold) {
                                onConfigChange(config.copy(teamSize = ts))
                            }
                        }
                    }
                }
            }

            // Right: Bot count, Difficulty, Modifiers
            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .border(1.dp, ElectricViolet.copy(alpha = 0.55f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CANTIDAD DE BOTS IA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                        Text("${config.botCount} Bots", fontSize = 11.sp, fontWeight = FontWeight.Black, color = WarmGold)
                    }
                    Slider(
                        value = config.botCount.toFloat(),
                        onValueChange = { onConfigChange(config.copy(botCount = it.toInt().coerceIn(1, 16))) },
                        valueRange = 1f..16f,
                        steps = 14
                    )

                    Text("DIFICULTAD DE BOTS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonMagenta)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BotDifficulty.entries.forEach { diff ->
                            RoomChoiceChip(diff.label, config.botDifficulty == diff, NeonMagenta) {
                                onConfigChange(config.copy(botDifficulty = diff))
                            }
                        }
                    }

                    Text("REGLAS ESPECIALES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = HoloGreen)
                    RuleToggleRow(
                        title = "Zona Rápida",
                        subtitle = "Acelera el cierre de la tormenta segura",
                        checked = config.fastZone
                    ) { onConfigChange(config.copy(fastZone = it)) }
                    RuleToggleRow(
                        title = "Paredes Gloo Infinitas",
                        subtitle = "Despliega cobertura táctica sin agotarla",
                        checked = config.infiniteGloo
                    ) { onConfigChange(config.copy(infiniteGloo = it)) }
                    RuleToggleRow(
                        title = "Baja Gravedad",
                        subtitle = "Saltos tácticos altos y menor caída",
                        checked = config.lowGravity
                    ) { onConfigChange(config.copy(lowGravity = it)) }
                }
            }
        }
    }
}

@Composable
fun TournamentScreen(
    profile: UserProfile?,
    currentRoundIndex: Int,
    isChampion: Boolean,
    onPlayRound: (Int) -> Unit,
    onResetTournament: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val clampedRound = currentRoundIndex.coerceIn(0, 2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tournament_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
                }
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = WarmGold, modifier = Modifier.size(24.dp))
                Column {
                    Text("COPA CIBERNÉTICA · TEMPORADA 7", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = WarmGold)
                    Text("Torneo local de 3 rondas eliminatorias vs IA · Copas ganadas: ${profile?.tournamentsWon ?: 0}", fontSize = 9.5.sp, color = TextSecondary)
                }
            }
            OutlinedButton(
                onClick = onResetTournament,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                Spacer(Modifier.width(4.dp))
                Text("NUEVO TORNEO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
        }

        Spacer(Modifier.height(8.dp))

        if (isChampion) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    .background(Brush.horizontalGradient(listOf(WarmGold.copy(alpha = 0.28f), ElectricViolet.copy(alpha = 0.25f))))
                    .border(1.5.dp, WarmGold, CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.WorkspacePremium, null, tint = WarmGold, modifier = Modifier.size(30.dp))
                    Column {
                        Text("¡CAMPEÓN DE LA COPA CIBERNÉTICA!", fontSize = 13.sp, fontWeight = FontWeight.Black, color = WarmGold)
                        Text("Desbloqueaste Título 'Campeón Copa Cyber' y Marco 'Estelar Mítico'.", fontSize = 10.sp, color = TextPrimary)
                    }
                }
                Button(
                    onClick = onResetTournament,
                    colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack)
                ) {
                    Text("REPETIR COPA", fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // 3-Round Bracket Row
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EvolutionCatalog.tournamentRounds.forEach { round ->
                val completed = isChampion || round.roundIndex < clampedRound
                val active = !isChampion && round.roundIndex == clampedRound
                val accent = when {
                    completed -> HoloGreen
                    active -> WarmGold
                    else -> TextSecondary
                }
                Surface(
                    color = PanelGlass,
                    shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(if (active) 2.dp else 1.dp, accent.copy(alpha = if (active || completed) 0.9f else 0.35f), CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("FASE ${round.roundIndex + 1}/3", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                when {
                                    completed -> Icon(Icons.Default.CheckCircle, "Completada", tint = HoloGreen, modifier = Modifier.size(18.dp))
                                    active -> Icon(Icons.Default.EmojiEvents, "Activa", tint = WarmGold, modifier = Modifier.size(18.dp))
                                    else -> Icon(Icons.Default.Lock, "Bloqueada", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(round.title, fontSize = 13.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                            Text(round.subtitle, fontSize = 10.sp, color = TextSecondary)
                            Text("Mapa: ${round.mapId.label} · ${round.botCount} Bots (${round.botDifficulty.label})", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidBlack.copy(alpha = 0.65f))
                                    .border(1.dp, WarmGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text("RECOMPENSA", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                    Text("+${round.rewardCoins} Monedas · +${round.rewardDiamonds} ◆ · +${round.rewardXp} XP", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = WarmGold)
                                }
                            }
                        }

                        Button(
                            onClick = { onPlayRound(round.roundIndex) },
                            enabled = active,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) WarmGold else Color(0xFF1F2D4A),
                                contentColor = if (active) VoidBlack else TextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .let { if (active) it.testTag("tournament_play_button") else it }
                        ) {
                            Text(
                                when {
                                    completed -> "SUPERADA ✓"
                                    active -> "JUGAR RONDA"
                                    else -> "BLOQUEADA"
                                },
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomChoiceChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else VoidBlack.copy(alpha = 0.55f))
            .border(1.dp, if (selected) accent else TextSecondary.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (selected) accent else TextPrimary)
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(VoidBlack.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, fontSize = 9.sp, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
