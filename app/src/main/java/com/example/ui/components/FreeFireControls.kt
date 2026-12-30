package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Multi-touch-safe virtual joystick inspired by Free Fire:
 * frosted circular pad, directional ticks, auto-sprint lock ring feedback,
 * and strict pointer-ID tracking so camera/fire touches never hijack movement.
 */
@Composable
fun FreeFireJoystick(
    sizeDp: Dp,
    sprintActive: Boolean,
    onMove: (Float, Float) -> Unit
) {
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    val ringColor = when {
        sprintActive -> HoloGreen.copy(alpha = 0.85f)
        dragging -> NeonCyan.copy(alpha = 0.9f)
        else -> Color.White.copy(alpha = 0.42f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(VoidBlack.copy(alpha = if (dragging) 0.46f else 0.28f))
            .border(1.5.dp, ringColor, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    dragging = true
                    val maxR = size.width * 0.35f
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    fun update(px: Float, py: Float) {
                        var dx = px - cx
                        var dy = py - cy
                        val d = hypot(dx, dy)
                        if (d > maxR && d > 0f) {
                            dx = (dx / d) * maxR
                            dy = (dy / d) * maxR
                        }
                        knobX = dx
                        knobY = dy
                        onMove((dx / maxR).coerceIn(-1f, 1f), (dy / maxR).coerceIn(-1f, 1f))
                    }

                    update(down.position.x, down.position.y)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.pressed) {
                            update(change.position.x, change.position.y)
                            change.consume()
                        } else {
                            change.consume()
                            break
                        }
                    } while (true)
                    dragging = false
                    knobX = 0f
                    knobY = 0f
                    onMove(0f, 0f)
                }
            }
            .testTag("virtual_joystick")
    ) {
        // Free Fire directional ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.42f
            val c = Offset(size.width / 2f, size.height / 2f)
            val tickLen = size.minDimension * 0.08f
            val tickCol = Color.White.copy(alpha = if (dragging) 0.7f else 0.35f)
            drawLine(tickCol, Offset(c.x, c.y - r), Offset(c.x, c.y - r + tickLen), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(tickCol, Offset(c.x, c.y + r), Offset(c.x, c.y + r - tickLen), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(tickCol, Offset(c.x - r, c.y), Offset(c.x - r + tickLen, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(tickCol, Offset(c.x + r, c.y), Offset(c.x + r - tickLen, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = size.minDimension * 0.22f,
                center = c,
                style = Stroke(width = 2f)
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(sizeDp * 0.38f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = if (dragging) 0.78f else 0.48f),
                            (if (sprintActive) HoloGreen else NeonCyan).copy(alpha = if (dragging) 0.52f else 0.28f)
                        )
                    )
                )
                .border(1.8.dp, if (sprintActive) HoloGreen else Color.White.copy(alpha = 0.75f), CircleShape)
        )
    }
}

/**
 * Large Free Fire style hold-to-fire button supporting simultaneous drag-to-aim
 * (e.g. pulling upward slightly to track headshots) with strict pointer-ID isolation.
 */
@Composable
fun FreeFireFireButton(
    sizeDp: Dp,
    active: Boolean,
    isPrimary: Boolean,
    testTag: String,
    onFiringChange: (Boolean) -> Unit,
    onAimDrag: ((Float, Float) -> Unit)? = null
) {
    val outerRing = when {
        active -> WarmGold
        isPrimary -> WarmGold.copy(alpha = 0.92f)
        else -> Color.White.copy(alpha = 0.6f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        if (active) NeonMagenta.copy(alpha = 0.72f) else VoidBlack.copy(alpha = 0.52f),
                        VoidBlack.copy(alpha = if (active) 0.55f else 0.32f)
                    )
                )
            )
            .border(
                width = if (isPrimary) 2.5.dp else 1.5.dp,
                color = outerRing,
                shape = CircleShape
            )
            .pointerInput(onAimDrag != null) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    var lastX = down.position.x
                    var lastY = down.position.y
                    onFiringChange(true)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.pressed) {
                            val dx = change.position.x - lastX
                            val dy = change.position.y - lastY
                            lastX = change.position.x
                            lastY = change.position.y
                            if (onAimDrag != null && (dx != 0f || dy != 0f)) {
                                onAimDrag(dx, dy)
                            }
                            change.consume()
                        } else {
                            change.consume()
                            break
                        }
                    } while (true)
                    onFiringChange(false)
                }
            }
            .testTag(testTag)
    ) {
        if (isPrimary) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 6.dp.toPx()
                drawCircle(
                    color = if (active) NeonMagenta.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.35f),
                    radius = (size.minDimension / 2f) - inset,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Icon(
            imageVector = Icons.Default.GpsFixed,
            contentDescription = if (isPrimary) "Disparar" else "Disparo izquierdo",
            tint = if (active) WarmGold else Color.White,
            modifier = Modifier.size(if (isPrimary) sizeDp * 0.42f else sizeDp * 0.46f)
        )
    }
}

/**
 * Frosted circular tactical button (Jump, Crouch, Slide, Sprint, Aim, Reload, Gloo).
 * Guarantees >= 48.dp touch target and supports optional circular progress ring.
 */
@Composable
fun FreeFireCircleButton(
    label: String,
    icon: ImageVector,
    sizeDp: Dp,
    active: Boolean = false,
    accent: Color = Color.White,
    progress: Float? = null,
    badgeText: String? = null,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    val borderColor = when {
        !enabled -> TextSecondary.copy(alpha = 0.28f)
        active -> accent
        else -> Color.White.copy(alpha = 0.42f)
    }
    val bgColor = when {
        !enabled -> VoidBlack.copy(alpha = 0.45f)
        active -> accent.copy(alpha = 0.34f)
        else -> VoidBlack.copy(alpha = 0.38f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(bgColor)
            .border(if (active) 2.dp else 1.2.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        if (progress != null && progress > 0f && progress < 1f) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    size = Size(size.width, size.height)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else if (enabled) Color.White else TextSecondary,
                modifier = Modifier.size((sizeDp * 0.40f).coerceIn(16.dp, 24.dp))
            )
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                    color = if (active) accent else Color.White,
                    maxLines = 1
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, fontWeight = FontWeight.Bold),
                    color = if (active) accent else Color.White.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Hero ability orb with circular cooldown sweep ring.
 */
@Composable
fun FreeFireAbilityOrb(
    tag: String,
    label: String,
    cooldown: Float,
    maxCooldown: Float,
    accent: Color,
    sizeDp: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val ready = cooldown <= 0f
    val progress = if (ready || maxCooldown <= 0f) 1f else (1f - cooldown / maxCooldown).coerceIn(0f, 1f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (ready) accent.copy(alpha = 0.28f) else VoidBlack.copy(alpha = 0.56f))
            .border(1.5.dp, if (ready) accent else Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(enabled = ready, onClick = onClick)
            .testTag(testTag)
    ) {
        if (!ready) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = accent.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    size = Size(size.width, size.height)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (ready) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                    color = accent
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 5.5.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            } else {
                Text(
                    text = "${cooldown.roundToInt()}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Top-right Free Fire style active weapon readout + instant reload tap + swap slot chip.
 */
@Composable
fun FreeFireWeaponPanel(
    weaponName: String,
    secondaryWeaponName: String,
    ammoInMag: Int,
    magSize: Int,
    reserveAmmo: Int,
    reloading: Boolean,
    reloadProgress: Float,
    onReload: () -> Unit,
    onSwap: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Active weapon card (tap to reload)
        Column(
            modifier = Modifier
                .width(138.dp)
                .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 6.dp))
                .background(VoidBlack.copy(alpha = 0.56f))
                .border(1.dp, if (ammoInMag <= 3 && !reloading) AlertRed else Color.White.copy(alpha = 0.35f), CutCornerShape(topStart = 8.dp, bottomEnd = 6.dp))
                .clickable(onClick = onReload)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weaponName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (reloading) "REC." else "$ammoInMag/$reserveAmmo",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Black),
                    color = if (ammoInMag <= 3) AlertRed else Color.White
                )
            }
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = {
                    if (reloading) reloadProgress.coerceIn(0f, 1f)
                    else (ammoInMag.toFloat() / magSize.coerceAtLeast(1)).coerceIn(0f, 1f)
                },
                color = if (reloading) WarmGold else if (ammoInMag <= 3) AlertRed else Color.White.copy(alpha = 0.85f),
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
        }

        // Swap weapon chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(6.dp))
                .background(VoidBlack.copy(alpha = 0.50f))
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                .clickable(onClick = onSwap)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("swap_button")
        ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = "Cambiar arma", tint = WarmGold, modifier = Modifier.size(14.dp))
            Text(
                text = secondaryWeaponName.ifBlank { "ARMA" },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact Free Fire style bottom-center HP / Shield / EP bar.
 */
@Composable
fun FreeFireVitalBar(
    hp: Int,
    maxHp: Int,
    shield: Int,
    energy: Float,
    maxEnergy: Float,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .width(196.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EP ${energy.toInt()}/${maxEnergy.toInt()}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = WarmGold
            )
            if (shield > 0) {
                Text(
                    text = "ESC $shield",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = NeonCyan
                )
            }
            Text(
                text = "HP $hp/$maxHp",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Black),
                color = if (hp > 35) Color.White else AlertRed
            )
        }
        LinearProgressIndicator(
            progress = { (energy / maxEnergy.coerceAtLeast(1f)).coerceIn(0f, 1f) },
            color = WarmGold,
            trackColor = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(3.dp)
        )
        if (shield > 0) {
            LinearProgressIndicator(
                progress = { (shield.toFloat() / 100f).coerceIn(0f, 1f) },
                color = NeonCyan,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
        }
        LinearProgressIndicator(
            progress = { (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = if (hp > 35) HoloGreen else AlertRed,
            trackColor = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
    }
}
