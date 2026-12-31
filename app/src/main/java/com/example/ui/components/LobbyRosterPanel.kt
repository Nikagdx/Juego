package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CharacterRosterSlot
import com.example.data.model.CyberRosterCatalog
import com.example.data.model.SkinRarity
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LobbyAccentIce
import com.example.ui.theme.LobbyAmberCta
import com.example.ui.theme.LobbyBorderAccent
import com.example.ui.theme.LobbyBorderThin
import com.example.ui.theme.LobbyDarkBase
import com.example.ui.theme.LobbyPanelDark
import com.example.ui.theme.LobbyPanelDarkSolid
import com.example.ui.theme.LobbyPanelSteel
import com.example.ui.theme.LobbyPanelSteelSolid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class RosterFilter(val label: String) {
    GLB("GLB"),
    ALL("20"),
    MYTHIC("MÍT."),
    LEGENDARY("LEG."),
    EPIC("ÉP.")
}

/**
 * Compact collapsible right-side portrait panel for CYBERCLUB Lobby,
 * organizing the 20-character anime roster by rarity.
 * Only the 4 authentic GLB models are tagged as ready; Miku, Ryo, and other
 * pending characters are clearly labeled as pending GLB without fake 3D assets.
 */
@Composable
fun LobbyCharacterPortraitPanel(
    equippedSkinId: String,
    equippedSlotId: String? = null,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectSlot: (CharacterRosterSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(RosterFilter.ALL) }

    val filteredSlots = remember(filter) {
        when (filter) {
            RosterFilter.GLB -> CyberRosterCatalog.availableGlbOnly
            RosterFilter.ALL -> CyberRosterCatalog.sortedByRarity
            RosterFilter.MYTHIC -> CyberRosterCatalog.sortedByRarity.filter { it.rarity == SkinRarity.MYTHIC }
            RosterFilter.LEGENDARY -> CyberRosterCatalog.sortedByRarity.filter { it.rarity == SkinRarity.LEGENDARY }
            RosterFilter.EPIC -> CyberRosterCatalog.sortedByRarity.filter { it.rarity == SkinRarity.EPIC }
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Collapse / Expand tab handle (compact)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .width(20.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                .background(LobbyPanelDark)
                .border(1.dp, LobbyBorderAccent, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                .clickable(onClick = onToggleExpanded)
                .testTag("lobby_roster_toggle_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                contentDescription = if (expanded) "Ocultar retratos" else "Ver personajes",
                tint = LobbyAccentIce,
                modifier = Modifier.size(14.dp)
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier
                    .width(196.dp)
                    .height(186.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(LobbyPanelDarkSolid)
                    .border(1.dp, LobbyBorderThin, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "PERSONAJES",
                        fontFamily = RajdhaniFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LobbyAccentIce,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        "${filteredSlots.size} · RAREZA",
                        fontFamily = InterFamily,
                        fontSize = 7.sp,
                        color = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    RosterFilter.entries.forEach { f ->
                        val active = f == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) LobbyAmberCta else LobbyPanelSteel)
                                .border(0.8.dp, if (active) LobbyAmberCta else LobbyBorderThin, RoundedCornerShape(3.dp))
                                .clickable { filter = f }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("lobby_roster_filter_${f.name.lowercase()}")
                        ) {
                            Text(
                                f.label,
                                fontFamily = RajdhaniFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) LobbyDarkBase else TextPrimary
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredSlots, key = { it.slotId }) { slot ->
                        val isEquipped = if (equippedSlotId != null) slot.slotId == equippedSlotId
                        else (slot.glbAvailable && slot.skinId == equippedSkinId)
                        val rarityColor = Color(slot.rarity.colorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isEquipped) LobbyPanelSteelSolid
                                    else LobbyDarkBase.copy(alpha = 0.72f)
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isEquipped -> LobbyAmberCta
                                        slot.glbAvailable -> rarityColor.copy(alpha = 0.65f)
                                        else -> LobbyBorderThin
                                    },
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable { onSelectSlot(slot) }
                                .padding(4.dp)
                                .testTag("lobby_roster_slot_${slot.slotId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Stylized portrait avatar (real drawable for Miku icon, colored monogram badge for others)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(slot.accentColorHex).copy(alpha = 0.85f), Color(slot.secondaryColorHex))
                                        )
                                    )
                                    .border(1.dp, rarityColor, RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slot.portraitResName == "cyberclub_app_icon_1798649688161") {
                                    Image(
                                        painter = painterResource(id = R.drawable.cyberclub_app_icon_1798649688161),
                                        contentDescription = slot.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = slot.displayName.take(2).uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TextPrimary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        slot.displayName,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isEquipped) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(HoloGreen)
                                        )
                                    }
                                }
                                Text(
                                    if (slot.glbAvailable) "${slot.rarityLabel} · GLB"
                                    else "${slot.rarityLabel} · VAR.",
                                    fontSize = 6.7.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (slot.glbAvailable) rarityColor else NeonCyan,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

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
