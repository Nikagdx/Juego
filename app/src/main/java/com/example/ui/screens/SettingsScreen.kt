package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AimAssistLevel
import com.example.data.model.BotDifficulty
import com.example.data.model.ControlConfig
import com.example.data.model.GraphicsQuality
import com.example.data.model.LobbyMusicTrack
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
fun SettingsScreen(
    quality: GraphicsQuality,
    controlConfig: ControlConfig,
    isGuest: Boolean = false,
    onSelectQuality: (GraphicsQuality) -> Unit,
    onUpdateControlConfig: (ControlConfig) -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CutCornerShape(6.dp)).background(PanelGlass).testTag("back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
            }
            Text("OPCIONES: GRÁFICOS, AUDIO, CONTROLES Y CUENTA", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        }
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Graphics & Audio column
            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.weight(1f).border(1.dp, NeonCyan.copy(alpha = 0.55f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Calidad: Baja / Alta", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        val isLowSelected = quality == GraphicsQuality.LOW || quality == GraphicsQuality.MEDIUM
                        listOf(
                            Triple(GraphicsQuality.LOW, "BAJA", isLowSelected),
                            Triple(GraphicsQuality.HIGH, "ALTA", !isLowSelected)
                        ).forEach { (q, label, sel) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) NeonCyan.copy(alpha = 0.3f) else VoidBlack.copy(alpha = 0.5f))
                                    .border(1.dp, if (sel) NeonCyan else TextSecondary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable { onSelectQuality(q) }
                                    .testTag("graphics_${q.name.lowercase()}")
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = TextPrimary)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sombras y reflejos", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = controlConfig.shadowsEnabled, onCheckedChange = { onUpdateControlConfig(controlConfig.copy(shadowsEnabled = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mostrar FPS", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = controlConfig.showFps, onCheckedChange = { onUpdateControlConfig(controlConfig.copy(showFps = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(30, 60).forEach { cap ->
                            val sel = controlConfig.fpsCap == cap
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) HoloGreen.copy(alpha = 0.25f) else VoidBlack.copy(alpha = 0.5f))
                                    .border(1.dp, if (sel) HoloGreen else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdateControlConfig(controlConfig.copy(fpsCap = cap)) }
                            ) {
                                Text("$cap FPS", fontSize = 10.sp, color = TextPrimary)
                            }
                        }
                    }

                    Text("AUDIO Y MÚSICA DEL LOBBY", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Audio activo", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = controlConfig.soundEnabled, onCheckedChange = { onUpdateControlConfig(controlConfig.copy(soundEnabled = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        LobbyMusicTrack.entries.forEach { tr ->
                            val sel = controlConfig.lobbyMusicTrack == tr
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) WarmGold.copy(alpha = 0.25f) else VoidBlack.copy(alpha = 0.5f))
                                    .border(1.dp, if (sel) WarmGold else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdateControlConfig(controlConfig.copy(lobbyMusicTrack = tr)) }
                            ) {
                                Text(tr.label, fontSize = 10.sp, color = TextPrimary)
                            }
                        }
                    }
                    LabeledSlider("Volumen general", controlConfig.masterVolume, 0f..1f) {
                        onUpdateControlConfig(controlConfig.copy(masterVolume = it))
                    }
                    LabeledSlider("Música", controlConfig.musicVolume, 0f..1f) {
                        onUpdateControlConfig(controlConfig.copy(musicVolume = it))
                    }
                    LabeledSlider("Efectos (SFX)", controlConfig.sfxVolume, 0f..1f) {
                        onUpdateControlConfig(controlConfig.copy(sfxVolume = it))
                    }
                }
            }

            // Controls, Aim Assist, Bot Difficulty & Account column
            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.weight(1f).border(1.dp, ElectricViolet.copy(alpha = 0.65f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("ASISTENCIA DE APUNTADO Y BATTLE ROYALE", style = MaterialTheme.typography.labelLarge, color = ElectricViolet)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Aim Assist (suave, sin auto-disparo)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = controlConfig.aimAssistEnabled, onCheckedChange = { onUpdateControlConfig(controlConfig.copy(aimAssistEnabled = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-Loot en Battle Royale", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = controlConfig.brAutoLoot, onCheckedChange = { onUpdateControlConfig(controlConfig.copy(brAutoLoot = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        AimAssistLevel.entries.forEach { lvl ->
                            val sel = controlConfig.aimAssistLevel == lvl
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) ElectricViolet.copy(alpha = 0.32f) else VoidBlack.copy(alpha = 0.5f))
                                    .border(1.dp, if (sel) ElectricViolet else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdateControlConfig(controlConfig.copy(aimAssistLevel = lvl)) }
                            ) {
                                Text(lvl.label.uppercase(), fontSize = 10.sp, color = TextPrimary)
                            }
                        }
                    }

                    Text("DIFICULTAD DE BOTS", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        BotDifficulty.entries.forEach { d ->
                            val sel = controlConfig.botDifficulty == d
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) WarmGold.copy(alpha = 0.25f) else VoidBlack.copy(alpha = 0.5f))
                                    .border(1.dp, if (sel) WarmGold else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable { onUpdateControlConfig(controlConfig.copy(botDifficulty = d)) }
                            ) {
                                Text(d.label.uppercase(), fontSize = 9.sp, color = TextPrimary)
                            }
                        }
                    }

                    LabeledSlider("Sensibilidad horizontal", controlConfig.horizontalSensitivity, 0.35f..2.2f) {
                        onUpdateControlConfig(controlConfig.copy(horizontalSensitivity = it))
                    }
                    LabeledSlider("Sensibilidad vertical", controlConfig.verticalSensitivity, 0.35f..2.0f) {
                        onUpdateControlConfig(controlConfig.copy(verticalSensitivity = it))
                    }
                    LabeledSlider("Distancia cámara 3ª persona", controlConfig.cameraDistance, 2.7f..5.0f) {
                        onUpdateControlConfig(controlConfig.copy(cameraDistance = it))
                    }
                    LabeledSlider("Tamaño joystick", controlConfig.joystickScale, 0.7f..1.4f) {
                        onUpdateControlConfig(controlConfig.copy(joystickScale = it))
                    }
                    LabeledSlider("Tamaño botones", controlConfig.buttonsScale, 0.7f..1.4f) {
                        onUpdateControlConfig(controlConfig.copy(buttonsScale = it))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenProfile, modifier = Modifier.weight(1f)) {
                            Text("PERFIL", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onUpdateControlConfig(ControlConfig()) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary),
                            modifier = Modifier.weight(1f).testTag("reset_controls_button")
                        ) { Text("RESTABLECER", fontSize = 11.sp) }
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGuest) NeonCyan.copy(alpha = 0.25f) else NeonMagenta.copy(alpha = 0.28f),
                            contentColor = if (isGuest) NeonCyan else NeonMagenta
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (isGuest) "SALIR DE INVITADO / INICIAR CON GOOGLE" else "CERRAR SESIÓN")
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
        )
    }
}
