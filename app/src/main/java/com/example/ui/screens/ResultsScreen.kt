package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.foundation.layout.size
import com.example.data.model.GameMode
import com.example.data.model.MatchResult
import com.example.data.model.MatchRewardSaveState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgeRow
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
fun ResultsScreen(
    result: MatchResult,
    profile: UserProfile?,
    saveState: MatchRewardSaveState,
    isTournamentMatch: Boolean,
    onRetrySave: () -> Unit,
    onBackToLobby: () -> Unit,
    onPlayAgain: () -> Unit
) {
    BackHandler { onBackToLobby() }
    val isTraining = result.mode == GameMode.TRAINING || saveState is MatchRewardSaveState.TrainingNoReward
    val accent = when {
        isTraining -> NeonCyan
        result.victory -> HoloGreen
        else -> NeonMagenta
    }
    val isSaving = saveState is MatchRewardSaveState.Saving || saveState is MatchRewardSaveState.Idle

    val xpValue = when (saveState) {
        is MatchRewardSaveState.Saved -> "+${saveState.outcome.xpAdded}"
        is MatchRewardSaveState.TrainingNoReward -> "0"
        is MatchRewardSaveState.Error -> "--"
        MatchRewardSaveState.Saving, MatchRewardSaveState.Idle -> "..."
    }
    val rpValue = when (saveState) {
        is MatchRewardSaveState.Saved -> {
            val d = saveState.outcome.appliedRpDelta
            "${if (d >= 0L) "+" else ""}$d"
        }
        is MatchRewardSaveState.TrainingNoReward -> "0"
        is MatchRewardSaveState.Error -> "--"
        MatchRewardSaveState.Saving, MatchRewardSaveState.Idle -> "..."
    }
    val rpColor = when (saveState) {
        is MatchRewardSaveState.Saved -> if (saveState.outcome.appliedRpDelta >= 0L) HoloGreen else NeonMagenta
        is MatchRewardSaveState.Error -> NeonMagenta
        else -> NeonCyan
    }
    val coinsValue = when (saveState) {
        is MatchRewardSaveState.Saved -> "+${saveState.outcome.coinsAdded}"
        is MatchRewardSaveState.TrainingNoReward -> "0"
        is MatchRewardSaveState.Error -> "--"
        MatchRewardSaveState.Saving, MatchRewardSaveState.Idle -> "..."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidBlack, accent.copy(alpha = 0.22f), VoidBlack)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            color = PanelGlass,
            shape = CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp),
            modifier = Modifier
                .widthIn(min = 420.dp, max = 680.dp)
                .border(2.dp, accent, CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Text(
                    text = when {
                        isTraining -> "ENTRENAMIENTO"
                        result.mode.isBattleRoyale -> if (result.victory) "¡#1 VICTORIA ROYALE!" else "PUESTO #${result.placement}/${result.totalPlayers}"
                        result.victory -> "¡VICTORIA!"
                        else -> "DERROTA"
                    },
                    style = MaterialTheme.typography.displayLarge,
                    color = accent
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(profile?.displayName ?: "CyberPilot", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    if (profile != null) BadgeRow(profile.badgeEnums)
                }
                Text(
                    text = buildString {
                        if (isTournamentMatch) append("TORNEO · ")
                        append("${result.mode.label} · ${result.mapId.label} · BOTS: ${result.botDifficulty.label.uppercase()}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isTournamentMatch) WarmGold else TextSecondary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResultMetric(if (isTraining) "PRÁCTICA" else "KILLS", "${result.kills}", NeonCyan, Modifier.weight(1f))
                    ResultMetric("DAÑO", "${result.damage}", NeonMagenta, Modifier.weight(1f))
                    ResultMetric("XP", xpValue, ElectricViolet, Modifier.weight(1f))
                    ResultMetric("RP", rpValue, rpColor, Modifier.weight(1f))
                    ResultMetric("MONEDAS", coinsValue, WarmGold, Modifier.weight(1f))
                }

                when (saveState) {
                    MatchRewardSaveState.Idle,
                    MatchRewardSaveState.Saving -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack.copy(alpha = 0.72f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("results_saving_banner")
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonCyan)
                            Text(
                                "Guardando y confirmando recompensas antes de acreditar...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                    is MatchRewardSaveState.Saved -> {
                        val o = saveState.outcome
                        val diaText = if (o.diamondsAdded > 0L) " · +${o.diamondsAdded} ◆" else ""
                        val cloudLabel = if (saveState.isCloud) "confirmado en Firebase" else "confirmado localmente"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(HoloGreen.copy(alpha = 0.14f))
                                .border(1.dp, HoloGreen.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("results_saved_banner")
                        ) {
                            Text(
                                "Guardado $cloudLabel$diaText · Pase +${o.battlePassXpAdded} XP · RP total: ${o.newRankPoints}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HoloGreen
                            )
                        }
                    }
                    is MatchRewardSaveState.Error -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonMagenta.copy(alpha = 0.16f))
                                .border(1.5.dp, NeonMagenta, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("results_error_banner")
                        ) {
                            Text(
                                text = "Error al guardar: ${saveState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Button(
                                onClick = onRetrySave,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = VoidBlack),
                                shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                                modifier = Modifier.height(48.dp).testTag("results_retry_button")
                            ) {
                                Text("Reintentar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    MatchRewardSaveState.TrainingNoReward -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonCyan.copy(alpha = 0.12f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("results_training_notice")
                        ) {
                            Text(
                                "Modo Entrenamiento: no suma monedas, XP, pase, bajas ni victorias.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                }

                if (result.replayEvents.isNotEmpty() && !isTraining) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("LÍNEA DE TIEMPO TÁCTICA", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            result.replayEvents.take(8).forEach { ev ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(VoidBlack.copy(alpha = 0.68f))
                                        .border(1.dp, Color(ev.type.colorHex).copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text("${ev.timeSec}s · ${ev.type.label}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(ev.type.colorHex))
                                    Text(ev.label, fontSize = 8.5.sp, color = TextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = onBackToLobby,
                        colors = ButtonDefaults.buttonColors(containerColor = VoidBlack, contentColor = TextPrimary),
                        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .border(1.dp, NeonCyan, CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
                            .testTag("results_lobby_button")
                    ) {
                        Text("VOLVER AL LOBBY", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onPlayAgain,
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                        modifier = Modifier.height(50.dp).testTag("results_replay_button")
                    ) {
                        Text("JUGAR NUEVAMENTE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(VoidBlack.copy(alpha = 0.65f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .border(1.dp, color.copy(alpha = 0.45f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
