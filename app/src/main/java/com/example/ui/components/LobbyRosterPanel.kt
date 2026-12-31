package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LobbyAccentIce
import com.example.ui.theme.LobbyAmberCta
import com.example.ui.theme.LobbyBorderThin
import com.example.ui.theme.LobbyDarkBase
import com.example.ui.theme.LobbyPanelDark
import com.example.ui.theme.LobbyPanelSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Direct hero actions right on the Lobby stage: Vestuario, Habilidades, Inspeccionar + compact zoom controls.
 */
@Composable
fun LobbyHeroActionBar(
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onWardrobe: () -> Unit,
    onAbilities: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(LobbyPanelDark)
            .border(1.dp, LobbyBorderThin, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        QuickStageChip("VESTUARIO", Icons.Default.Checkroom, LobbyAccentIce, "lobby_quick_wardrobe", onWardrobe)
        Box(modifier = Modifier.width(1.dp).height(14.dp).background(LobbyBorderThin))
        QuickStageChip("HABILIDADES", Icons.Default.AutoAwesome, NeonCyan, "lobby_quick_abilities", onAbilities)
        Box(modifier = Modifier.width(1.dp).height(14.dp).background(LobbyBorderThin))
        QuickStageChip("INSPECCIÓN", Icons.Default.Visibility, LobbyAmberCta, "lobby_quick_inspect", onInspect)
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(LobbyBorderThin)
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(26.dp)
                .clickable(onClick = onZoomOut)
                .testTag("lobby_zoom_out_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = TextPrimary, modifier = Modifier.size(13.dp))
        }
        Text(
            "${(zoom * 100).toInt()}%",
            fontFamily = InterFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Medium,
            color = LobbyAccentIce
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(26.dp)
                .clickable(onClick = onZoomIn)
                .testTag("lobby_zoom_in_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Acercar", tint = TextPrimary, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun QuickStageChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            label,
            fontFamily = RajdhaniFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = TextPrimary,
            maxLines = 1
        )
    }
}

/**
 * Compact left-rail block containing Vestuario, Habilidades, Inspección,
 * plus discreet zoom `- / +` controls so the center viewport stays unobstructed.
 */
@Composable
fun LobbyLeftHeroActions(
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onWardrobe: () -> Unit,
    onAbilities: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(LobbyPanelDark)
            .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            LeftActionTile(
                label = "VEST.",
                contentDesc = "Vestuario",
                icon = Icons.Default.Checkroom,
                tint = LobbyAccentIce,
                testTag = "lobby_quick_wardrobe",
                onClick = onWardrobe,
                modifier = Modifier.weight(1f)
            )
            LeftActionTile(
                label = "HAB.",
                contentDesc = "Habilidades",
                icon = Icons.Default.AutoAwesome,
                tint = NeonCyan,
                testTag = "lobby_quick_abilities",
                onClick = onAbilities,
                modifier = Modifier.weight(1f)
            )
            LeftActionTile(
                label = "INSP.",
                contentDesc = "Inspección",
                icon = Icons.Default.Visibility,
                tint = LobbyAmberCta,
                testTag = "lobby_quick_inspect",
                onClick = onInspect,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(LobbyDarkBase.copy(alpha = 0.65f))
                .border(0.5.dp, LobbyBorderThin, RoundedCornerShape(2.dp))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(22.dp)
                    .clickable(onClick = onZoomOut)
                    .testTag("lobby_zoom_out_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = LobbyAccentIce, modifier = Modifier.size(12.dp))
            }
            Text(
                text = "ZOOM ${(zoom * 100).toInt()}%",
                fontFamily = InterFamily,
                fontSize = 7.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(22.dp)
                    .clickable(onClick = onZoomIn)
                    .testTag("lobby_zoom_in_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Acercar", tint = LobbyAccentIce, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun LeftActionTile(
    label: String,
    contentDesc: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(2.dp))
            .background(LobbyPanelSteel)
            .border(0.6.dp, LobbyBorderThin, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = RajdhaniFamily,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            color = TextPrimary,
            maxLines = 1
        )
    }
}
