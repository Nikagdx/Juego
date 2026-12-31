package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrPhase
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
import com.example.ui.components.FreeFireAbilityOrb
import com.example.ui.components.FreeFireCircleButton
import com.example.ui.components.FreeFireFireButton
import com.example.ui.components.FreeFireJoystick
import com.example.ui.components.FreeFireVitalBar
import com.example.ui.components.FreeFireWeaponPanel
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
import kotlin.math.min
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
    var rightFiring by remember { mutableStateOf(false) }
    var leftFiring by remember { mutableStateOf(false) }
    var aiming by remember { mutableStateOf(false) }
    var crouching by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var showBag by remember { mutableStateOf(false) }
    var frontLookLocked by remember { mutableStateOf(false) }
    var draggingEye by remember { mutableStateOf(false) }

    fun pushInput() {
        onInputChanged(
            PlayerInputState(
                moveX = moveX,
                moveY = moveY,
                sprint = sprint,
                firing = rightFiring || leftFiring,
                aiming = aiming,
                crouching = crouching
            )
        )
    }

    fun applyCameraDrag(dx: Float, dy: Float, gain: Float = 1f) {
        val dyaw = -dx * 0.0052f * controlConfig.horizontalSensitivity * gain
        val dpitch = -dy * 0.0042f * controlConfig.verticalSensitivity * gain
        engine.rotateCamera(dyaw, dpitch)
    }

    fun applyFreeLookDrag(dx: Float, dy: Float) {
        val dyaw = -dx * 0.0068f * controlConfig.horizontalSensitivity
        val dpitch = -dy * 0.0048f * controlConfig.verticalSensitivity
        engine.rotateFreeLook(dyaw, dpitch)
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

        // Multi-touch-safe camera look surface behind HUD controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlConfig.horizontalSensitivity, controlConfig.verticalSensitivity) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val pointerId = down.id
                        var lastX = down.position.x
                        var lastY = down.position.y
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (change.pressed) {
                                if (!change.isConsumed) {
                                    val dx = change.position.x - lastX
                                    val dy = change.position.y - lastY
                                    applyCameraDrag(dx, dy)
                                    change.consume()
                                }
                                lastX = change.position.x
                                lastY = change.position.y
                            } else {
                                break
                            }
                        } while (true)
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

        // Dynamic Crosshair + Hitmarker (expands with recoil & movement, dark outline for sunlit sky readability)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseGap = if (hud.aiming) 5f else 11f
            val dynamicBloom = hud.recoilKick * 18f + hud.moveSpeedNorm * (if (hud.aiming) 4f else 9f)
            val gap = baseGap + dynamicBloom
            val len = if (hud.aiming) 12f else 10f
            val crossColor = when {
                hud.hitmarkerAlpha > 0.25f && hud.hitmarkerHeadshot -> WarmGold
                hud.aiming -> WarmGold
                else -> NeonCyan
            }
            val outline = VoidBlack.copy(alpha = 0.72f)
            drawLine(outline, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(outline, radius = 3.8f, center = Offset(cx, cy))
            drawCircle(crossColor, radius = 2.4f, center = Offset(cx, cy))

            if (hud.hitmarkerAlpha > 0.05f) {
                val hmScale = 1f + hud.hitmarkerAlpha * 0.35f
                val hmCol = (if (hud.hitmarkerHeadshot) WarmGold else NeonMagenta).copy(alpha = hud.hitmarkerAlpha)
                val hmOutline = VoidBlack.copy(alpha = hud.hitmarkerAlpha * 0.75f)
                val d1 = 7f * hmScale
                val d2 = (if (hud.hitmarkerHeadshot) 22f else 18f) * hmScale
                drawLine(hmOutline, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(hmOutline, Offset(cx + d2, cy - d2), Offset(cx + d1, cy - d1), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(hmOutline, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(hmOutline, Offset(cx + d2, cy + d2), Offset(cx + d1, cy + d1), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(hmCol, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 4.2f, cap = StrokeCap.Round)
                drawLine(hmCol, Offset(cx + d2, cy - d2), Offset(cx + d1, cy - d1), strokeWidth = 4.2f, cap = StrokeCap.Round)
                drawLine(hmCol, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 4.2f, cap = StrokeCap.Round)
                drawLine(hmCol, Offset(cx + d2, cy + d2), Offset(cx + d1, cy + d1), strokeWidth = 4.2f, cap = StrokeCap.Round)
            }
        }

        // Projected 3D Floating Damage Popups (outlined + pop-in scale + crit styling)
        if (hud.damagePopups.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                hud.damagePopups.forEach { pop ->
                    val a = pop.alpha.coerceIn(0f, 1f)
                    val fadeAlpha = (a * 1.45f).coerceIn(0f, 1f)
                    val popScale = when {
                        a > 0.78f -> 0.9f + ((a - 0.78f) / 0.22f) * (if (pop.isCrit) 0.55f else 0.35f)
                        else -> 0.9f
                    }
                    val liftPx = ((1f - a) * 28f).roundToInt()
                    val px = (pop.normX * wPx).roundToInt() - (if (pop.isCrit) 30 else 20)
                    val py = (pop.normY * hPx).roundToInt() - 22 - liftPx
                    val mainColor = if (pop.isCrit) AlertRed else Color.White
                    val glowColor = if (pop.isCrit) WarmGold else Color.Black
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset(px, py) }
                            .graphicsLayer {
                                scaleX = popScale
                                scaleY = popScale
                                alpha = fadeAlpha
                            }
                            .then(
                                if (pop.isCrit) {
                                    Modifier
                                        .background(VoidBlack.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .border(1.dp, WarmGold.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                } else {
                                    Modifier.padding(horizontal = 2.dp)
                                }
                            )
                    ) {
                        Text(
                            text = if (pop.isCrit) "${pop.amount}!" else "${pop.amount}",
                            style = TextStyle(
                                fontSize = if (pop.isCrit) 21.sp else 16.sp,
                                fontWeight = FontWeight.Black,
                                color = mainColor,
                                shadow = Shadow(
                                    color = glowColor,
                                    offset = Offset(1.5f, 1.5f),
                                    blurRadius = if (pop.isCrit) 6f else 4f
                                )
                            )
                        )
                    }
                }
            }
        }

        // Responsive Free Fire HUD Overlay
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val adaptiveScale = (min(maxHeight.value, maxWidth.value * 0.58f) / 390f).coerceIn(0.86f, 1.18f)
            val joyScale = (controlConfig.joystickScale * adaptiveScale).coerceIn(0.75f, 1.35f)
            val btnScale = (controlConfig.buttonsScale * adaptiveScale).coerceIn(0.78f, 1.35f)

            val joySize = (116f * joyScale).dp
            val fireMainSize = (84f * btnScale).dp
            val fireLeftSize = (54f * joyScale).dp
            val actionSize = (50f * btnScale).dp
            val leftActionSize = (48f * joyScale).dp

            // --- TOP BAR: Minimap/Identity (Left) | Match Status (Center) | Pause + Weapon Panel (Right) ---
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Top-left: Player badge + Minimap (Free Fire HUD 3 style)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        MinimapOverlay(
                            dots = hud.minimapDots,
                            glooWalls = hud.minimapWalls,
                            mapBlocks = engine.map.blocks,
                            mapHalfSize = hud.mapHalfSize,
                            sizeDp = (74f * adaptiveScale).dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp))
                                    .background(VoidBlack.copy(alpha = 0.52f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(profile?.displayName ?: "TÚ", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                if (profile != null) BadgeRow(profile.badgeEnums, compact = true)
                                if (controlConfig.showFps) {
                                    Text("${fps} FPS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = HoloGreen)
                                }
                            }
                            if (hud.proximityAlert) {
                                Text(
                                    "⚠ ENEMIGO CERCA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Black),
                                    color = NeonMagenta,
                                    modifier = Modifier
                                        .background(VoidBlack.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (hud.inQuantumField) {
                                Text(
                                    "⚡ QUANTUM ACTIVO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = NeonCyan,
                                    modifier = Modifier
                                        .background(VoidBlack.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Top-center: Alive / Round / Compass / Banner / Kill Feed
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .background(VoidBlack.copy(alpha = 0.52f))
                            .border(
                                1.dp,
                                if (hud.outsideSafeZone) AlertRed else Color.White.copy(alpha = 0.32f),
                                CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                    ) {
                        if (hud.isBattleRoyale) {
                            Text("VIVOS ${hud.aliveCount}/${hud.totalBrPlayers}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = WarmGold)
                            Text("· ${hud.compassDegrees}°", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Text("· K:${hud.kills}", style = MaterialTheme.typography.labelSmall, color = HoloGreen)
                            if (hud.safeZoneTimerSec > 0) {
                                Text("· Z ${hud.safeZoneTimerSec}s", style = MaterialTheme.typography.labelSmall, color = ElectricViolet)
                            }
                        } else if (engine.mode == GameMode.TRAINING) {
                            Text("PRÁCTICA · ${hud.kills} BAJAS", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = NeonCyan)
                        } else {
                            Text("${hud.playerRounds}", style = MaterialTheme.typography.titleMedium, color = HoloGreen)
                            Text("R${hud.roundNumber} · ${formatTimer(hud.roundTimerSec)}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${hud.enemyRounds}", style = MaterialTheme.typography.titleMedium, color = NeonMagenta)
                        }
                    }
                    if (hud.outsideSafeZone) {
                        Text(
                            "¡FUERA DE ZONA SEGURA!",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                            color = AlertRed,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .background(VoidBlack.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (hud.bannerText.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = hud.bannerText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = WarmGold,
                            modifier = Modifier
                                .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                    if (hud.elimFeed.isNotEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(top = 3.dp)
                        ) {
                            hud.elimFeed.take(2).forEach { ev ->
                                Text(
                                    ev,
                                    fontSize = 9.sp,
                                    color = TextPrimary,
                                    modifier = Modifier
                                        .background(VoidBlack.copy(alpha = 0.58f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Top-right: Pause + Free Fire Weapon Panel (tap to reload) + Slot Swap chip
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FreeFireWeaponPanel(
                            weaponName = hud.weaponName,
                            secondaryWeaponName = hud.secondaryWeaponName,
                            ammoInMag = hud.ammoInMag,
                            magSize = hud.magSize,
                            reserveAmmo = hud.reserveAmmo,
                            reloading = hud.reloading,
                            reloadProgress = hud.reloadProgress,
                            onReload = { engine.startReload() },
                            onSwap = { engine.swapWeapon() }
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (frontLookLocked || draggingEye) NeonCyan.copy(alpha = 0.28f)
                                    else VoidBlack.copy(alpha = 0.55f)
                                )
                                .border(
                                    1.dp,
                                    if (frontLookLocked || draggingEye) NeonCyan else Color.White.copy(alpha = 0.35f),
                                    RoundedCornerShape(8.dp)
                                )
                                .pointerInput(controlConfig.horizontalSensitivity, controlConfig.verticalSensitivity) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val pointerId = down.id
                                        var lastX = down.position.x
                                        var lastY = down.position.y
                                        var totalMove = 0f
                                        draggingEye = false
                                        down.consume()
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            val dx = change.position.x - lastX
                                            val dy = change.position.y - lastY
                                            totalMove += kotlin.math.hypot(dx, dy)
                                            if (totalMove > 10f) {
                                                draggingEye = true
                                                applyFreeLookDrag(dx, dy)
                                            }
                                            lastX = change.position.x
                                            lastY = change.position.y
                                            change.consume()
                                        }
                                        if (draggingEye) {
                                            draggingEye = false
                                            engine.setFreeLookActive(false)
                                        } else {
                                            frontLookLocked = engine.toggleFrontCamera()
                                        }
                                    }
                                }
                                .testTag("combat_freelook_eye_btn")
                        ) {
                            Icon(
                                Icons.Default.Visibility,
                                contentDescription = if (frontLookLocked) "Volver cámara atrás" else "Cámara libre / frente",
                                tint = if (frontLookLocked || draggingEye) NeonCyan else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                paused = true
                                engine.setPaused(true)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .testTag("pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pausa", tint = Color.White)
                        }
                    }
                    if (frontLookLocked || draggingEye) {
                        Text(
                            text = if (frontLookLocked) "VISTA FRONTAL (MIRA FIJA)" else "CÁMARA LIBRE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonCyan,
                            modifier = Modifier
                                .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // --- BOTTOM CENTER: Contextual Action Bar + Compact Free Fire Vital Bar ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) NeonCyan.copy(alpha = 0.35f) else VoidBlack.copy(alpha = 0.58f))
                                    .border(1.dp, if (sel) NeonCyan else TextSecondary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable { engine.equipTrainingWeapon(w.id) }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(w.category.label.take(6).uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = TextPrimary)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(WarmGold.copy(alpha = 0.25f))
                                .border(1.dp, WarmGold, RoundedCornerShape(6.dp))
                                .clickable { engine.toggleTrainingBots() }
                                .padding(horizontal = 8.dp)
                        ) {
                            Text("BOT +/-", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = WarmGold)
                        }
                    }
                }

                if (hud.isBattleRoyale) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (hud.brPhase == BrPhase.DROPSHIP) {
                            Button(
                                onClick = { engine.jumpFromDropship() },
                                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack)
                            ) { Text("SALTAR DE LA NAVE", fontWeight = FontWeight.Black) }
                        } else if (hud.brPhase == BrPhase.SPECTATING) {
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
                            if (hud.bandages > 0) BrMiniBtn("VENDA (${hud.bandages})", Color(0xFF4ADE80)) { engine.useBandage() }
                            if (hud.energyDrinks > 0) BrMiniBtn("BEB. (${hud.energyDrinks})", NeonCyan) { engine.useEnergyDrink() }
                            BrMiniBtn("PIN", WarmGold) { engine.dropMapPin() }
                        }
                    }
                }

                FreeFireVitalBar(
                    hp = hud.hp,
                    maxHp = hud.maxHp,
                    shield = hud.shield,
                    energy = hud.energy,
                    maxEnergy = hud.maxEnergy
                )
            }

            // Bag Modal
            if (showBag) {
                Surface(
                    color = PanelGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.5.dp, ElectricViolet, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("INVENTARIO BR", color = WarmGold, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("Mochila Nv.${hud.backpackLevel} · Casco Nv.${hud.helmetLevel} · Chaleco Nv.${hud.vestLevel}", color = TextPrimary, fontSize = 11.sp)
                        Text("Botiquines: ${hud.medkits} · Vendas: ${hud.bandages} · Bebidas: ${hud.energyDrinks}", color = HoloGreen, fontSize = 11.sp)
                        Text("Arma: ${hud.weaponName} · Reserva: ${hud.reserveAmmo}", color = NeonCyan, fontSize = 11.sp)
                        Button(onClick = { showBag = false }) { Text("CERRAR", fontSize = 10.sp) }
                    }
                }
            }

            // --- LEFT CONTROLS (Free Fire HUD 3/4 Arc): Left Fire, Sprint, Gloo, Joystick, Bag/Medkit ---
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                // Upper left arc: secondary left-thumb fire + sprint + instant gloo wall
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FreeFireFireButton(
                        sizeDp = fireLeftSize,
                        active = leftFiring,
                        isPrimary = false,
                        testTag = "fire_button_left",
                        onFiringChange = {
                            leftFiring = it
                            pushInput()
                        }
                    )
                    FreeFireCircleButton(
                        label = "CORRER",
                        icon = Icons.Default.DirectionsRun,
                        sizeDp = leftActionSize,
                        active = sprint,
                        accent = HoloGreen,
                        testTag = "sprint_button",
                        onClick = {
                            sprint = !sprint
                            pushInput()
                        }
                    )
                    FreeFireCircleButton(
                        label = "GLOO",
                        icon = Icons.Default.Shield,
                        sizeDp = leftActionSize,
                        active = hud.glooCooldown <= 0f && hud.glooCharges > 0,
                        accent = NeonCyan,
                        badgeText = if (hud.glooCooldown > 0f) "${hud.glooCooldown.roundToInt()}s" else "x${hud.glooCharges}",
                        enabled = hud.glooCooldown <= 0f && hud.glooCharges > 0,
                        testTag = "gloo_button",
                        onClick = { engine.deployGlooWall() }
                    )
                }

                // Bottom left row: Backpack/Medkit (BR) + Large Frosted Joystick
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hud.isBattleRoyale && hud.brPhase == BrPhase.ACTIVE) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (hud.medkits > 0) {
                                FreeFireCircleButton(
                                    label = "CURAR",
                                    icon = Icons.Default.LocalHospital,
                                    sizeDp = leftActionSize,
                                    active = false,
                                    accent = HoloGreen,
                                    badgeText = "x${hud.medkits}",
                                    testTag = "medkit_button",
                                    onClick = { engine.useMedkit() }
                                )
                            }
                            FreeFireCircleButton(
                                label = "BOLSA",
                                icon = Icons.Default.Inventory2,
                                sizeDp = leftActionSize,
                                active = showBag,
                                accent = ElectricViolet,
                                testTag = "bag_button",
                                onClick = { showBag = !showBag }
                            )
                        }
                    }
                    FreeFireJoystick(
                        sizeDp = joySize,
                        sprintActive = sprint,
                        onMove = { dx, dy ->
                            moveX = dx
                            moveY = dy
                            pushInput()
                        }
                    )
                }
            }

            // --- RIGHT CONTROLS (Free Fire Combat Arc): Abilities row + Aim/Jump/Reload/Fire + Crouch/Slide ---
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                // Hero 3-Ability Row with circular cooldown sweep rings
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FreeFireAbilityOrb(
                        tag = "H1",
                        label = hud.abilityName.take(6).uppercase(),
                        cooldown = hud.abilityCooldown,
                        maxCooldown = hud.abilityMaxCooldown,
                        accent = NeonCyan,
                        sizeDp = actionSize,
                        testTag = "ability_primary_button",
                        onClick = { engine.activatePrimary() }
                    )
                    FreeFireAbilityOrb(
                        tag = "H2",
                        label = hud.secondaryAbilityName.take(6).uppercase(),
                        cooldown = hud.secondaryCooldown,
                        maxCooldown = hud.secondaryMaxCooldown,
                        accent = ElectricViolet,
                        sizeDp = actionSize,
                        testTag = "ability_secondary_button",
                        onClick = { engine.activateSecondary() }
                    )
                    FreeFireAbilityOrb(
                        tag = "ULT",
                        label = hud.ultimateAbilityName.take(6).uppercase(),
                        cooldown = hud.ultimateCooldown,
                        maxCooldown = hud.ultimateMaxCooldown,
                        accent = NeonMagenta,
                        sizeDp = actionSize,
                        testTag = "ability_ultimate_button",
                        onClick = { engine.activateUltimate() }
                    )
                }

                // Upper combat arc: Aim (Scope) + Jump
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    FreeFireCircleButton(
                        label = "MIRA",
                        icon = Icons.Default.FilterCenterFocus,
                        sizeDp = actionSize,
                        active = aiming,
                        accent = WarmGold,
                        testTag = "aim_button",
                        onClick = {
                            aiming = !aiming
                            pushInput()
                        }
                    )
                    FreeFireCircleButton(
                        label = "SALTO",
                        icon = Icons.Default.KeyboardArrowUp,
                        sizeDp = actionSize,
                        active = false,
                        accent = HoloGreen,
                        testTag = "jump_button",
                        onClick = { engine.jump() }
                    )
                }

                // Main combat cluster: Reload + Large Fire (drag-to-aim enabled!) + Crouch/Slide bottom row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FreeFireCircleButton(
                            label = if (hud.reloading) "REC." else "RECAR.",
                            icon = Icons.Default.Refresh,
                            sizeDp = actionSize,
                            active = hud.reloading,
                            accent = WarmGold,
                            progress = if (hud.reloading) hud.reloadProgress else null,
                            testTag = "reload_button",
                            onClick = { engine.startReload() }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FreeFireCircleButton(
                                label = "DESL.",
                                icon = Icons.Default.FastForward,
                                sizeDp = actionSize,
                                active = hud.activeSlide,
                                accent = NeonCyan,
                                testTag = "slide_button",
                                onClick = { engine.slide() }
                            )
                            FreeFireCircleButton(
                                label = "AGACH.",
                                icon = Icons.Default.KeyboardDoubleArrowDown,
                                sizeDp = actionSize,
                                active = crouching,
                                accent = ElectricViolet,
                                testTag = "crouch_button",
                                onClick = {
                                    crouching = !crouching
                                    pushInput()
                                }
                            )
                        }
                    }

                    // Large primary hold-to-fire button supporting drag-to-aim headshot flicks
                    FreeFireFireButton(
                        sizeDp = fireMainSize,
                        active = rightFiring,
                        isPrimary = true,
                        testTag = "fire_button",
                        onFiringChange = {
                            rightFiring = it
                            pushInput()
                        },
                        onAimDrag = { dx, dy ->
                            applyCameraDrag(dx, dy, gain = 0.85f)
                        }
                    )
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
            .background(VoidBlack.copy(alpha = 0.72f))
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
