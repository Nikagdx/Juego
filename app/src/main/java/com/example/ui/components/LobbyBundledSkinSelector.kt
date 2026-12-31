package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BundledCharacterSkin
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
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Compact selector bar placed above the lobby hero action bar so users can cycle
 * through all `.glb` skins bundled in `assets/models/characters/` or open the grid picker.
 */
@Composable
fun LobbyBundledSkinChipBar(
    skins: List<BundledCharacterSkin>,
    selectedFileName: String?,
    fallbackLabel: String,
    onSelectFile: (String) -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (skins.isEmpty()) return
    val currentIndex = skins.indexOfFirst { it.fileName == selectedFileName }
    val activeLabel = if (currentIndex >= 0) skins[currentIndex].displayName else fallbackLabel
    val counterText = if (currentIndex >= 0) "${currentIndex + 1}/${skins.size}" else "${skins.size} GLB"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(LobbyPanelDark)
            .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
            .padding(horizontal = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(22.dp)
                .clickable {
                    val nextIdx = if (currentIndex <= 0) skins.lastIndex else currentIndex - 1
                    onSelectFile(skins[nextIdx].fileName)
                }
                .testTag("lobby_skin_prev_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Skin anterior",
                tint = LobbyAccentIce,
                modifier = Modifier.size(14.dp)
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenPicker)
                .padding(horizontal = 2.dp, vertical = 3.dp)
                .testTag("lobby_skin_picker_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.GridView,
                contentDescription = "Abrir selector de skins",
                tint = LobbyAmberCta,
                modifier = Modifier.size(10.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (currentIndex >= 0) activeLabel.uppercase() else "SKINS",
                fontFamily = RajdhaniFamily,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = counterText,
                fontFamily = InterFamily,
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Medium,
                color = LobbyAccentIce,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(22.dp)
                .clickable {
                    val nextIdx = if (currentIndex < 0) 0 else (currentIndex + 1) % skins.size
                    onSelectFile(skins[nextIdx].fileName)
                }
                .testTag("lobby_skin_next_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Siguiente skin",
                tint = LobbyAccentIce,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Clean translucent modal listing all bundled GLB skins from `assets/models/characters/`.
 */
@Composable
fun LobbyBundledSkinPickerDialog(
    skins: List<BundledCharacterSkin>,
    selectedFileName: String?,
    onSelectFile: (String) -> Unit,
    onResetToEquipped: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0x99050A0E))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(LobbyPanelDarkSolid)
                .border(1.dp, LobbyBorderAccent, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
                .padding(14.dp)
                .testTag("lobby_skin_picker_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = null,
                        tint = LobbyAmberCta,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "SKINS DISPONIBLES (${skins.size})",
                            fontFamily = RajdhaniFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "assets/models/characters/",
                            fontFamily = InterFamily,
                            fontSize = 9.sp,
                            color = TextSecondary
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedFileName != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(LobbyPanelSteel)
                                .border(1.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
                                .clickable(onClick = onResetToEquipped)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("lobby_skin_reset_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "EQUIPADO",
                                fontFamily = RajdhaniFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = LobbyAccentIce
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("lobby_skin_picker_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar selector", tint = TextPrimary)
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(skins, key = { it.fileName }) { item ->
                    val isSelected = item.fileName == selectedFileName
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) LobbyPanelSteelSolid else LobbyDarkBase.copy(alpha = 0.8f))
                            .border(
                                width = if (isSelected) 1.5.dp else 0.8.dp,
                                color = if (isSelected) LobbyAmberCta else LobbyBorderThin,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onSelectFile(item.fileName) }
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                            .testTag("lobby_skin_item_${item.id}"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.displayName,
                                fontFamily = RajdhaniFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) LobbyAmberCta else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (item.isCoreHero) LobbyAmberCta.copy(alpha = 0.2f) else LobbyPanelSteel)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = item.badge,
                                    fontFamily = InterFamily,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (item.isCoreHero) LobbyAmberCta else LobbyAccentIce
                                )
                            }
                        }
                        Text(
                            text = item.fileName,
                            fontFamily = InterFamily,
                            fontSize = 7.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
