package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ControlConfig
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.UserProfile
import com.example.game.CombatEngine
import com.example.game.Cyber3DCombatView
import com.example.game.HudSnapshot
import com.example.game.PlayerInputState
import com.example.ui.components.BadgeRow
import com.example.ui.components.MinimapOverlay
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun CombatScreen(
    engine: CombatEngine,
    profile: UserProfile?,
    hud: HudSnapshot,
    quality: GraphicsQuality,
    controlConfig: ControlConfig,
    fps: Int,
    inputProvider: () -> PlayerInputState,
    onInputChanged: (PlayerInputState) -> Unit,
    onHudSnapshot: (HudSnapshot) -> Unit,
    onFpsSample: (Int) -> Unit,
    onExitToLobby: () -> Unit,
    onFinishTraining: () -> Unit
) {
    var moveX by remember { mutableStateOf(0f) }
    var moveY by remember { mutableStateOf(0f) }
    var sprint by remember { mutableStateOf(false) }
    var firing by remember { mutableStateOf(false) }
    var aiming by remember { mutableStateOf(false) }
    var crouching by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var showBag by remember { mutableStateOf(false) }

    fun pushInput() {
        onInputChanged(PlayerInputState(moveX, moveY, sprint, firing, aiming, crouching))
    }

    BackHandler {
        paused = !paused
        engine.setPaused(paused)
    }

    val equippedSkin = remember(profile?.selectedSkinId) {
        GameCatalog.skin(GameCatalog.normalizeSkinId(profile?.selectedSkinId))
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        // Real 3D OpenGL ES Combat Canvas
        Cyber3DCombatView(
            engine = engine,
            quality = quality,
            skin = equippedSkin,
            shadowsEnabled = controlConfig.shadowsEnabled,
            inputProvider = inputProvider,
            onHudSnapshot = onHudSnapshot,
            onFpsSample = onFpsSample,
            modifier = Modifier.fillMaxSize()
        )

        // Touch-drag camera look surface across the screen behind controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlConfig.horizontalSensitivity, controlConfig.verticalSensitivity) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dyaw = -dragAmount.x * 0.0052f * controlConfig.horizontalSensitivity
                        val dpitch = -dragAmount.y * 0.0042f * controlConfig.verticalSensitivity
                        engine.rotateCamera(dyaw, dpitch)
                    }
                }
        )

        // Red hurt vignette on damage
        if (hud.hurtVignetteAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.Transparent, AlertRed.copy(alpha = hud.hurtVignetteAlpha * 0.55f))
                        )
                    )
            )
        }

        // Dynamic Crosshair + Hitmarker
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val gap = if (hud.aiming) 5f else 11f
            val len = if (hud.aiming) 12f else 10f
            val crossColor = if (hud.aiming) WarmGold else NeonCyan
            drawLine(crossColor, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(crossColor, radius = 2.5f, center = Offset(cx, cy))

            if (hud.hitmarkerAlpha > 0.05f) {
                val hmCol = (if (hud.hitmarkerHeadshot) WarmGold else NeonMagenta).copy(alpha = hud.hitmarkerAlpha)
                val d1 = 8f
                val d2 = 20f
                drawLine(hmCol, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 4f)
                drawLine(hmCol, Offset(cx + d2, cy - d2), Offset(cx + d1, cy - d1), strokeWidth = 4f)
                drawLine(hmCol, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 4f)
                drawLine(hmCol, Offset(cx + d2, cy + d2), Offset(cx + d1, cy + d1), strokeWidth = 4f)
            }
        }

        // Projected 3D Floating Damage Popups
        if (hud.damagePopups.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                hud.damagePopups.forEach { pop ->
                    val px = (pop.normX * wPx).roundToInt() - 22
                    val py = (pop.normY * hPx).roundToInt() - 18
                    Text(
                        text = if (pop.isCrit) "${pop.amount}!" else "${pop.amount}",
                        fontSize = if (pop.isCrit) 21.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        color = (if (pop.isCrit) AlertRed else WarmGold).copy(alpha = pop.alpha.coerceIn(0f, 1f)),
                        modifier = Modifier.offset { IntOffset(px, py) }
                    )
                }
            }
        }

        // HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // --- TOP BAR: HP/Shield/Energy + Scoreboard/Timer + Minimap/Pause ---
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Player Name + Badges + HP/Shield/Energy
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp))
                            .background(PanelGlass)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(profile?.displayName ?: "TÚ", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        if (profile != null) BadgeRow(profile.badgeEnums, compact = true)
                        Text("BOT:${hud.botDifficultyLabel.uppercase()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WarmGold)
                        if (controlConfig.showFps) {
                            Text("${fps} FPS", style = MaterialTheme.typography.labelSmall, color = HoloGreen)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(205.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LinearProgressIndicator(
                                progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (hud.hp > 35) HoloGreen else AlertRed,
                                trackColor = VoidBlack.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth().height(7.dp)
                            )
                            if (hud.shield > 0) {
                                LinearProgressIndicator(
                                    progress = { (hud.shield.toFloat() / 100f).coerceIn(0f, 1f) },
                                    color = NeonCyan,
                                    trackColor = VoidBlack.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth().height(4.dp)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (hud.energy / hud.maxEnergy.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                                color = ElectricViolet,
                                trackColor = VoidBlack.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().height(4.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${hud.hp}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${hud.energy.toInt()}E", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ElectricViolet)
                        }
                    }

                    if (hud.proximityAlert) {
                        Text("⚠ ENEMIGO CERCANO", style = MaterialTheme.typography.labelSmall, color = NeonMagenta, modifier = Modifier.background(VoidBlack.copy(alpha = 0.75f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    if (hud.inQuantumField) {
                        Text("⚡ QUANTUM FIELD ACTIVO", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }

                // Center Scoreboard / BR Alive + Compass + Safe Zone
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .background(PanelGlass)
                            .border(1.dp, if (hud.outsideSafeZone) AlertRed else NeonCyan.copy(alpha = 0.55f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        if (hud.isBattleRoyale) {
                            Text("VIVOS ${hud.aliveCount}/${hud.totalBrPlayers}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = WarmGold)
                            Text("· ${hud.compassDegrees}°", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Text("· K:${hud.kills}", style = MaterialTheme.typography.labelSmall, color = HoloGreen)
                            if (hud.safeZoneTimerSec > 0) {
                                Text("· ZONA ${hud.safeZoneTimerSec}s", style = MaterialTheme.typography.labelSmall, color = ElectricViolet)
                            }
                        } else if (engine.mode == GameMode.TRAINING) {
                            Text("CAMPO DE TIRO · ${hud.kills} BAJAS", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = NeonCyan)
                        } else {
                            Text("${hud.playerRounds}", style = MaterialTheme.typography.titleLarge, color = HoloGreen)
                            Text("R${hud.roundNumber} · ${formatTimer(hud.roundTimerSec)}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${hud.enemyRounds}", style = MaterialTheme.typography.titleLarge, color = NeonMagenta)
                        }
                    }
                    if (hud.outsideSafeZone) {
                        Text(
                            "¡FUERA DE LA ZONA SEGURA!",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlertRed,
                            modifier = Modifier.background(VoidBlack.copy(alpha = 0.8f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (hud.bannerText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = hud.bannerText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = WarmGold,
                            modifier = Modifier
                                .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                    if (hud.elimFeed.isNotEmpty()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 4.dp)) {
                            hud.elimFeed.take(2).forEach { ev ->
                                Text(
                                    ev,
                                    fontSize = 9.sp,
                                    color = TextPrimary,
                                    modifier = Modifier.background(VoidBlack.copy(alpha = 0.6f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Right Minimap + Pause
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    MinimapOverlay(
                        dots = hud.minimapDots,
                        glooWalls = hud.minimapWalls,
                        mapBlocks = engine.map.blocks,
                        mapHalfSize = hud.mapHalfSize,
                        sizeDp = 78.dp
                    )
                    IconButton(
                        onClick = {
                            paused = true
                            engine.setPaused(true)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PanelGlass)
                            .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .testTag("pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pausa", tint = NeonCyan)
                    }
                }
            }

            // --- BOTTOM CENTER: Weapon Ammo Readout (+ Training weapon bar) ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
            ) {
                if (engine.mode == GameMode.TRAINING) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        GameCatalog.weapons.forEach { w ->
                            val sel = hud.weaponId == w.id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) NeonCyan.copy(alpha = 0.35f) else PanelGlass)
                                    .border(1.dp, if (sel) NeonCyan else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable { engine.equipTrainingWeapon(w.id) }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(w.category.label.take(6).uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(WarmGold.copy(alpha = 0.25f))
                                .border(1.dp, WarmGold, RoundedCornerShape(6.dp))
                                .clickable { engine.toggleTrainingBots() }
                                .padding(horizontal = 8.dp)
                        ) {
                            Text("BOT +/-", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WarmGold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                if (hud.isBattleRoyale) {
                    // Contextual BR action bar (Dropship Jump / Loot / Vehicle / Revive / Heals / Bag / Pin)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                        if (hud.brPhase == com.example.data.model.BrPhase.DROPSHIP) {
                            Button(
                                onClick = { engine.jumpFromDropship() },
                                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack)
                            ) { Text("SALTAR DE LA NAVE", fontWeight = FontWeight.Black) }
                        } else if (hud.brPhase == com.example.data.model.BrPhase.SPECTATING) {
                            Button(
                                onClick = { engine.cycleSpectator() },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary)
                            ) { Text("ESPECTAR: ${hud.spectateTargetName ?: "..."} (SIG.)", fontSize = 10.sp) }
                        } else {
                            if (hud.nearbyLootLabel != null) {
                                BrMiniBtn("BOTÍN", WarmGold) { engine.pickupNearbyLoot() }
                            }
                            if (hud.nearbyVehicle || hud.inVehicle) {
                                BrMiniBtn(if (hud.inVehicle) "BAJAR" else "SUBIR", NeonCyan) { engine.toggleVehicle() }
                            }
                            if (hud.nearbyDownedAlly) {
                                BrMiniBtn("REANIMAR", HoloGreen) { engine.reviveNearbyTeammate() }
                            }
                            if (hud.medkits > 0) BrMiniBtn("BOTIQUÍN (${hud.medkits})", HoloGreen) { engine.useMedkit() }
                            if (hud.bandages > 0) BrMiniBtn("VENDA (${hud.bandages})", Color(0xFF4ADE80)) { engine.useBandage() }
                            if (hud.energyDrinks > 0) BrMiniBtn("BEB. (${hud.energyDrinks})", NeonCyan) { engine.useEnergyDrink() }
                            BrMiniBtn("PIN", WarmGold) { engine.dropMapPin() }
                            BrMiniBtn("MOCHILA", ElectricViolet) { showBag = !showBag }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                        .background(PanelGlass)
                        .border(1.dp, NeonCyan.copy(alpha = 0.4f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(hud.weaponName, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Text(
                        text = if (hud.reloading) "RECARGANDO..." else "${hud.ammoInMag} / ${hud.reserveAmmo}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (hud.ammoInMag <= 3) AlertRed else TextPrimary
                    )
                }
            }

            if (showBag) {
                Surface(
                    color = PanelGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.5.dp, ElectricViolet, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("INVENTARIO BR", color = WarmGold, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("Mochila Nv.${hud.backpackLevel} · Casco Nv.${hud.helmetLevel} · Chaleco Nv.${hud.vestLevel}", color = TextPrimary, fontSize = 11.sp)
                        Text("Botiquines: ${hud.medkits} · Vendas: ${hud.bandages} · Bebidas: ${hud.energyDrinks}", color = HoloGreen, fontSize = 11.sp)
                        Text("Arma: ${hud.weaponName} · Reserva: ${hud.reserveAmmo}", color = NeonCyan, fontSize = 11.sp)
                        Button(onClick = { showBag = false }) { Text("CERRAR", fontSize = 10.sp) }
                    }
                }
            }

            // --- LEFT CONTROLS: Virtual Joystick + Sprint + Crouch + Slide ---
            val joyScale = controlConfig.joystickScale
            val joySize = (126f * joyScale).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset {
                        IntOffset(
                            (controlConfig.joystickOffsetX.dp.toPx()).roundToInt(),
                            (controlConfig.joystickOffsetY.dp.toPx()).roundToInt()
                        )
                    }
                    .padding(start = 6.dp, bottom = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VirtualJoystick(
                        sizeDp = joySize,
                        onMove = { dx, dy ->
                            moveX = dx
                            moveY = dy
                            pushInput()
                        }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TacticalToggleButton(
                            label = "CORRER",
                            icon = Icons.Default.DirectionsRun,
                            active = sprint,
                            accent = HoloGreen,
                            sizeDp = (49f * joyScale.coerceAtMost(1.12f)).dp,
                            testTag = "sprint_button",
                            onClick = {
                                sprint = !sprint
                                pushInput()
                            }
                        )
                        TacticalToggleButton(
                            label = "AGACH.",
                            icon = Icons.Default.Shield,
                            active = crouching,
                            accent = ElectricViolet,
                            sizeDp = (46f * joyScale.coerceAtMost(1.12f)).dp,
                            testTag = "crouch_button",
                            onClick = {
                                crouching = !crouching
                                pushInput()
                            }
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        if (hud.activeSlide) Color(0xFF5B8D91).copy(alpha = 0.78f) else Color(0xFF46515C).copy(alpha = 0.70f),
                                        Color(0xD90B111B)
                                    )
                                )
                            )
                            .border(2.dp, if (hud.activeSlide) Color(0xFFFFD36A) else Color(0xFFB8C5CF), CircleShape)
                            .clickable { engine.slide() }
                            .testTag("slide_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.DirectionsRun,
                                contentDescription = "Deslizar",
                                tint = if (hud.activeSlide) Color(0xFFFFD36A) else Color(0xFFEAF2F7),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                if (hud.activeSlide) "DESLIZANDO" else "DESLIZAR",
                                fontSize = 7.sp,
                                color = Color(0xFFEAF2F7),
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // --- RIGHT CONTROLS: Abilities (Q/E/ULT), Swap, Reload, Aim, Gloo, Jump, FIRE ---
            val btnScale = controlConfig.buttonsScale
            val fireSize = (86f * btnScale).dp
            val secSize = (49f * btnScale).dp
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset {
                        IntOffset(
                            (controlConfig.buttonsOffsetX.dp.toPx()).roundToInt(),
                            (controlConfig.buttonsOffsetY.dp.toPx()).roundToInt()
                        )
                    }
                    .padding(end = 6.dp, bottom = 6.dp)
            ) {
                // Hero 3-Ability Row: Primary / Secondary / Ultimate
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    AbilityOrbButton(
                        tag = "H1",
                        label = hud.abilityName.take(6).uppercase(),
                        cooldown = hud.abilityCooldown,
                        accent = NeonCyan,
                        sizeDp = secSize,
                        testTag = "ability_primary_button",
                        onClick = { engine.activatePrimary() }
                    )
                    AbilityOrbButton(
                        tag = "H2",
                        label = hud.secondaryAbilityName.take(6).uppercase(),
                        cooldown = hud.secondaryCooldown,
                        accent = ElectricViolet,
                        sizeDp = secSize,
                        testTag = "ability_secondary_button",
                        onClick = { engine.activateSecondary() }
                    )
                    AbilityOrbButton(
                        tag = "ULT",
                        label = hud.ultimateAbilityName.take(6).uppercase(),
                        cooldown = hud.ultimateCooldown,
                        accent = NeonMagenta,
                        sizeDp = secSize,
                        testTag = "ability_ultimate_button",
                        onClick = { engine.activateUltimate() }
                    )
                }
                // Weapon action row: Swap, Reload, Aim
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    TacticalActionButton("ARMA", Icons.Default.SwapHoriz, TextSecondary, secSize, "swap_button") {
                        engine.swapWeapon()
                    }
                    TacticalActionButton("RECAR.", Icons.Default.Refresh, WarmGold, secSize, "reload_button") {
                        engine.startReload()
                    }
                    TacticalToggleButton(
                        label = "MIRA",
                        icon = Icons.Default.FilterCenterFocus,
                        active = aiming,
                        accent = WarmGold,
                        sizeDp = secSize,
                        testTag = "aim_button",
                        onClick = {
                            aiming = !aiming
                            pushInput()
                        }
                    )
                }
                // Bottom action row: Gloo, Jump, FIRE
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(secSize)
                            .clip(CircleShape)
                            .background(if (hud.glooCooldown <= 0f && hud.glooCharges > 0) NeonCyan.copy(alpha = 0.28f) else VoidBlack.copy(alpha = 0.72f))
                            .border(
                                1.5.dp,
                                if (hud.glooCooldown <= 0f && hud.glooCharges > 0) NeonCyan else TextSecondary.copy(alpha = 0.4f),
                                CircleShape
                            )
                            .clickable { engine.deployGlooWall() }
                            .testTag("gloo_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (hud.glooCooldown > 0f) {
                                Text("${hud.glooCooldown.roundToInt()}s", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            } else {
                                Icon(Icons.Default.Shield, contentDescription = "Pared gloo", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Text("x${hud.glooCharges}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextPrimary)
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(secSize)
                            .clip(CircleShape)
                            .background(PanelGlass)
                            .border(1.5.dp, HoloGreen.copy(alpha = 0.7f), CircleShape)
                            .clickable { engine.jump() }
                            .testTag("jump_button")
                    ) {
                        Text("SALTO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HoloGreen)
                    }

                    // Hold-to-Fire Trigger Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(fireSize)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        if (firing) Color(0xFFFFC94A) else Color(0xFFB88B36).copy(alpha = 0.55f),
                                        VoidBlack.copy(alpha = 0.75f)
                                    )
                                )
                            )
                            .border(2.5.dp, Color(0xFFFFC94A), CircleShape)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    firing = true
                                    pushInput()
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                    firing = false
                                    pushInput()
                                }
                            }
                            .testTag("fire_button")
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = "Disparar", tint = Color(0xFFF7F4EC), modifier = Modifier.size(32.dp))
                    }
                }
            }
        }

        // Pause Modal
        if (paused) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(VoidBlack.copy(alpha = 0.78f))
            ) {
                Surface(
                    color = PanelGlass,
                    shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                    modifier = Modifier.border(1.5.dp, NeonCyan, CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("PAUSA", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
                        Button(
                            onClick = {
                                paused = false
                                engine.setPaused(false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                            modifier = Modifier.width(220.dp).height(48.dp)
                        ) { Text("CONTINUAR", style = MaterialTheme.typography.labelLarge) }
                        if (engine.mode == GameMode.TRAINING) {
                            Button(
                                onClick = onFinishTraining,
                                colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                modifier = Modifier.width(220.dp).height(48.dp)
                            ) { Text("VER RESULTADOS", style = MaterialTheme.typography.labelLarge) }
                        }
                        Button(
                            onClick = onExitToLobby,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary),
                            modifier = Modifier.width(220.dp).height(48.dp)
                        ) { Text("VOLVER AL LOBBY", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    sizeDp: Dp,
    onMove: (Float, Float) -> Unit
) {
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(VoidBlack.copy(alpha = 0.42f))
            .border(1.5.dp, Color(0xFFB7C3CC).copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val maxR = size.width * 0.34f
                    do {
                        val event = awaitPointerEvent()
                        val pt = event.changes.firstOrNull()
                        if (pt != null && pt.pressed) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            var dx = pt.position.x - cx
                            var dy = pt.position.y - cy
                            val d = hypot(dx, dy)
                            if (d > maxR && d > 0f) {
                                dx = (dx / d) * maxR
                                dy = (dy / d) * maxR
                            }
                            knobX = dx
                            knobY = dy
                            onMove((dx / maxR).coerceIn(-1f, 1f), (dy / maxR).coerceIn(-1f, 1f))
                            pt.consume()
                        }
                    } while (event.changes.any { it.pressed })
                    knobX = 0f
                    knobY = 0f
                    onMove(0f, 0f)
                }
            }
            .testTag("virtual_joystick")
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(sizeDp * 0.40f)
                .clip(CircleShape)
                .background(Color(0xFF9EADB8).copy(alpha = 0.48f))
                .border(2.dp, Color(0xFFE8EEF2), CircleShape)
        )
    }
}

@Composable
private fun TacticalToggleButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    sizeDp: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF6D8290).copy(alpha = 0.62f) else Color(0xCC111923))
            .border(1.5.dp, if (active) Color(0xFFFFD36A) else Color(0xFFB5C0C9).copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = if (active) accent else TextPrimary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun TacticalActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    sizeDp: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(PanelGlass)
            .border(1.dp, accent.copy(alpha = 0.6f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun AbilityOrbButton(
    tag: String,
    label: String,
    cooldown: Float,
    accent: Color,
    sizeDp: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val ready = cooldown <= 0f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (ready) accent.copy(alpha = 0.28f) else VoidBlack.copy(alpha = 0.72f))
            .border(
                1.5.dp,
                if (ready) accent else TextSecondary.copy(alpha = 0.4f),
                CircleShape
            )
            .clickable(enabled = ready, onClick = onClick)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (ready) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                    color = TextPrimary,
                    maxLines = 1
                )
            } else {
                Text(
                    "${cooldown.roundToInt()}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        }
    }
}

private fun formatTimer(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "%d:%02d".format(m, s)
}

@Composable
private fun BrMiniBtn(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.78f))
            .border(1.dp, accent, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("br_btn_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
            color = accent,
            maxLines = 1
        )
    }
}

