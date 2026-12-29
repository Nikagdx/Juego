package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BadgeType
import com.example.game.AABB
import com.example.game.CombatTeam
import com.example.game.MinimapDot
import com.example.ui.theme.BadgeCreatorPurple
import com.example.ui.theme.BadgeEliteBlack
import com.example.ui.theme.BadgeEliteRed
import com.example.ui.theme.BadgeVerifiedBlue
import com.example.ui.theme.BadgeVipGold
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BadgeRow(
    badges: List<BadgeType>,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val normalized = BadgeType.normalize(badges.map { it.id })
    if (normalized.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        normalized.forEach { badge ->
            BadgeChip(badge = badge, compact = compact)
        }
    }
}

@Composable
fun BadgeChip(badge: BadgeType, compact: Boolean = false) {
    val (bg, border, fg, icon) = when (badge) {
        BadgeType.VERIFIED -> Quad(
            BadgeVerifiedBlue.copy(alpha = 0.22f),
            BadgeVerifiedBlue,
            Color(0xFF7DD3FC),
            Icons.Default.Verified
        )
        BadgeType.CREATOR -> Quad(
            BadgeCreatorPurple.copy(alpha = 0.26f),
            BadgeCreatorPurple,
            Color(0xFFE9D5FF),
            Icons.Default.WorkspacePremium
        )
        BadgeType.VERIFIED_VIP -> Quad(
            BadgeVipGold.copy(alpha = 0.22f),
            BadgeVipGold,
            Color(0xFFFFE57F),
            Icons.Default.Star
        )
        BadgeType.VERIFIED_ELITE -> Quad(
            BadgeEliteBlack,
            BadgeEliteRed,
            Color(0xFFFF5E62),
            Icons.Default.Shield
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 1.dp else 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = badge.label,
            tint = border,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
        if (!compact) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = badge.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

private data class Quad(val bg: Color, val border: Color, val fg: Color, val icon: ImageVector)

@Composable
fun CurrencyPill(
    isDiamonds: Boolean,
    amount: Long,
    modifier: Modifier = Modifier
) {
    val accent = if (isDiamonds) NeonCyan else WarmGold
    val icon = if (isDiamonds) Icons.Default.Diamond else Icons.Default.MonetizationOn
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .background(PanelGlass)
            .border(1.dp, accent.copy(alpha = 0.55f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(icon, contentDescription = if (isDiamonds) "Diamantes" else "Monedas", tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = amount.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}

@Composable
fun CyberNavTile(
    label: String,
    icon: ImageVector,
    accent: Color = NeonCyan,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .background(PanelGlass)
            .border(1.dp, accent.copy(alpha = 0.48f), CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = TextPrimary
        )
    }
}

@Composable
fun CyberPlayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(54.dp)
            .clip(CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
            .background(Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF0099FF))))
            .border(2.dp, Color.White.copy(alpha = 0.55f), CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 32.dp)
            .testTag("play_button")
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp),
            color = VoidBlack
        )
    }
}

@Composable
fun MinimapOverlay(
    dots: List<MinimapDot>,
    glooWalls: List<Pair<Float, Float>>,
    mapBlocks: List<AABB>,
    mapHalfSize: Float,
    sizeDp: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
            .background(VoidBlack.copy(alpha = 0.72f))
            .border(1.5.dp, NeonCyan.copy(alpha = 0.65f), CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
    ) {
        Canvas(modifier = Modifier.size(sizeDp).padding(4.dp)) {
            val w = size.width
            val h = size.height
            fun toScreen(nx: Float, nz: Float): Offset =
                Offset(((nx + 1f) * 0.5f) * w, ((nz + 1f) * 0.5f) * h)

            // Draw solid map cover geometry
            for (b in mapBlocks) {
                if (!b.blocksPlayer) continue
                val tl = toScreen(b.minX / mapHalfSize, b.minZ / mapHalfSize)
                val br = toScreen(b.maxX / mapHalfSize, b.maxZ / mapHalfSize)
                drawRect(
                    color = Color(0xFF233968).copy(alpha = 0.8f),
                    topLeft = tl,
                    size = androidx.compose.ui.geometry.Size(
                        (br.x - tl.x).coerceAtLeast(1f),
                        (br.y - tl.y).coerceAtLeast(1f)
                    )
                )
            }

            // Gloo walls
            for ((wx, wz) in glooWalls) {
                val p = toScreen(wx, wz)
                drawCircle(NeonCyan, radius = 3.2f, center = p)
            }

            // Fighters
            for (d in dots) {
                if (!d.isVisible) continue
                val p = toScreen(d.normX, d.normZ)
                if (d.isPlayer) {
                    val fx = -sin(d.yaw)
                    val fz = -cos(d.yaw)
                    val path = Path().apply {
                        moveTo(p.x + fx * 10f, p.y + fz * 10f)
                        lineTo(p.x - fz * 5f - fx * 4f, p.y + fx * 5f - fz * 4f)
                        lineTo(p.x + fz * 5f - fx * 4f, p.y - fx * 5f - fz * 4f)
                        close()
                    }
                    drawPath(path, HoloGreen)
                } else {
                    val col = if (d.team == CombatTeam.PLAYER) NeonCyan else NeonMagenta
                    drawCircle(col, radius = 4.2f, center = p)
                }
            }
        }
    }
}
