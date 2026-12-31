package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CharacterRosterSlot
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.PlayerDirectoryEntry
import com.example.game.CharacterVariantStyles
import com.example.game.Cyber3DLobbyView
import com.example.game.GlbAssetRegistry
import com.example.game.GlbCharacterResolver
import com.example.game.GlbHeroModel
import com.example.game.GlbModelCache
import com.example.game.GlbPipelineSpec
import com.example.game.GlbValidationReport
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs
import kotlin.math.exp

enum class InspectTab(val label: String) {
    INFO("INFO"),
    OUTFIT("VESTUARIO"),
    ABILITIES("HABILID."),
    PIPELINE("GLB 3D")
}

/**
 * Full-screen 360° character inspection modal with pinch-to-zoom, +/- zoom buttons,
 * reset view, and tabs for inspection details, outfit/loadout, and abilities.
 */
@Composable
fun CharacterInspectOverlay(
    slot: CharacterRosterSlot,
    equippedWeaponId: String,
    equippedPetId: String,
    equippedGliderId: String,
    quality: GraphicsQuality,
    initialTab: InspectTab = InspectTab.INFO,
    isCurrentlyEquipped: Boolean,
    onEquipSlot: (() -> Unit)? = null,
    onOpenWardrobe: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val inPreview = LocalInspectionMode.current
    val character = remember(slot.characterId) { GameCatalog.character(slot.characterId) }
    val defaultSkin = remember(slot.skinId) { GameCatalog.skin(slot.skinId) }
    val weapon = remember(equippedWeaponId) { GameCatalog.weapon(equippedWeaponId) }
    val pet = remember(equippedPetId) { EvolutionCatalog.pet(equippedPetId) }
    val glider = remember(equippedGliderId) { GameCatalog.glider(equippedGliderId) }

    var overrideTestModel by remember(slot.slotId) { mutableStateOf<GlbHeroModel?>(null) }
    val effectiveSkin = remember(overrideTestModel, defaultSkin) {
        overrideTestModel?.let { GameCatalog.skin(it.id) } ?: defaultSkin
    }
    val activeGlbModel = remember(overrideTestModel, character.id, effectiveSkin?.id, effectiveSkin?.neonTrimColor, effectiveSkin?.primaryColor) {
        overrideTestModel ?: GlbCharacterResolver.resolve(character, effectiveSkin)
    }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var activeClip by remember(activeGlbModel) { mutableStateOf("idle") }
    var reportedClips by remember(activeGlbModel) { mutableStateOf<List<String>>(emptyList()) }
    var validationReport by remember(activeGlbModel) { mutableStateOf<GlbValidationReport?>(null) }
    var validating by remember { mutableStateOf(false) }

    var yaw by remember { mutableFloatStateOf(0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1.18f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(isDragging) {
        if (isDragging) return@LaunchedEffect
        var lastNs = 0L
        while (abs(yawVelocity) > 0.008f) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 1f / 60f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                yaw += yawVelocity * dt
                yawVelocity *= exp(-6.5f * dt)
            }
        }
        yawVelocity = 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .testTag("inspect_overlay_root")
    ) {
        if (inPreview) {
            Image(
                painter = painterResource(id = R.drawable.img_lobby_station_bg_1798743668793),
                contentDescription = "Fondo hangar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val activeVisualStyle = remember(overrideTestModel, slot.slotId) {
                if (overrideTestModel != null) null else CharacterVariantStyles.forSlot(slot.slotId)
            }
            Cyber3DLobbyView(
                character = character,
                skin = effectiveSkin,
                weapon = weapon,
                pet = pet,
                yawOffset = yaw,
                zoom = zoom,
                quality = quality,
                shadowsEnabled = true,
                rainEnabled = false,
                showCircularPlatform = true,
                requestedClipName = activeClip,
                onModelReport = { validationReport = it },
                onAvailableClips = { reportedClips = it },
                visualStyle = activeVisualStyle,
                lobbyBgResId = R.drawable.img_lobby_station_bg_1798743668793,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            isDragging = true
                            val deltaYaw = pan.x * 0.011f
                            yaw += deltaYaw
                            yawVelocity = (deltaYaw * 36f).coerceIn(-10f, 10f)
                            if (gestureZoom != 1f) {
                                zoom = (zoom * gestureZoom).coerceIn(0.65f, 1.8f)
                            }
                            isDragging = false
                        }
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VoidBlack.copy(alpha = 0.45f),
                        0.55f to Color.Transparent,
                        1.0f to VoidBlack.copy(alpha = 0.72f)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Top left close + hero identity
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                        .testTag("inspect_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar inspección", tint = TextPrimary)
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, Color(slot.accentColorHex).copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(slot.displayName.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                        Text(
                            slot.rarityLabel,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(slot.rarity.colorHex)
                        )
                    }
                    Text(
                        if (slot.glbAvailable) "360° GLB ORIGINAL · ${slot.baseGlbFileName} · 11 clips"
                        else "360° VARIANTE · Base ${slot.baseGlbFileName} · 11 clips",
                        fontSize = 8.sp,
                        color = if (slot.glbAvailable) HoloGreen else NeonCyan
                    )
                }
            }

            // Bottom left zoom controls (+ / - / Reset)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MatteSurfaceDark)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { zoom = (zoom - 0.15f).coerceIn(0.65f, 1.8f) },
                    modifier = Modifier.testTag("inspect_zoom_out_btn")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = TextPrimary)
                }
                Text(
                    "${(zoom * 100).toInt()}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { zoom = (zoom + 0.15f).coerceIn(0.65f, 1.8f) },
                    modifier = Modifier.testTag("inspect_zoom_in_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Acercar", tint = TextPrimary)
                }
                IconButton(
                    onClick = {
                        yaw = 0f
                        yawVelocity = 0f
                        zoom = 1.18f
                    },
                    modifier = Modifier.testTag("inspect_reset_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Restablecer vista", tint = TextSecondary)
                }
            }

            // Right details panel with tabs: Inspección / Vestuario / Habilidades
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(268.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MatteSurfaceDark.copy(alpha = 0.94f))
                    .border(1.dp, AccentPurple9333.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    InspectTab.entries.forEach { tab ->
                        val active = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (active) AccentPurpleA855 else VoidBlack.copy(alpha = 0.6f))
                                .border(1.dp, if (active) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(5.dp))
                                .clickable { activeTab = tab }
                                .padding(vertical = 6.dp)
                                .testTag("inspect_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.label,
                                fontSize = 7.8.sp,
                                fontWeight = FontWeight.Black,
                                color = if (active) VoidBlack else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    when (activeTab) {
                        InspectTab.INFO -> {
                            InfoLine("ROL", slot.roleLabel)
                            InfoLine("NOMBRE CLAVE", slot.codename)
                            InfoLine(
                                "MODELO 3D",
                                if (slot.glbAvailable) "GLB original: ${slot.baseGlbFileName}"
                                else "Variante sobre ${slot.baseGlbFileName}"
                            )
                            if (!slot.glbAvailable && slot.pendingGlbFileName != null) {
                                InfoLine("GLB PROPIO", "Pendiente (${slot.pendingGlbFileName})")
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("DESCRIPCIÓN", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                                    Text(slot.description, fontSize = 9.5.sp, color = TextPrimary)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, Color(slot.accentColorHex).copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("DISEÑO VISUAL", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(slot.accentColorHex))
                                    Text(slot.appearanceNote, fontSize = 9.sp, color = TextSecondary)
                                }
                            }
                        }
                        InspectTab.OUTFIT -> {
                            InfoLine("ASPECTO BASE", effectiveSkin?.name ?: slot.displayName)
                            InfoLine("ARMA EQUIPADA", weapon?.name ?: equippedWeaponId)
                            InfoLine("MASCOTA", pet?.name ?: equippedPetId)
                            InfoLine("PARACAÍDAS", glider?.name ?: equippedGliderId)
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenWardrobe()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurpleA855, contentColor = VoidBlack),
                                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("inspect_open_wardrobe_btn")
                            ) {
                                Icon(Icons.Default.Checkroom, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ABRIR VESTUARIO", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        InspectTab.ABILITIES -> {
                            AbilityInfoBox("PRINCIPAL", character.primaryAbility.name, character.primaryAbility.description, "${character.primaryAbility.cooldownSec.toInt()}s · ${character.primaryAbility.energyCost.toInt()}E", AccentPurpleA855, Icons.Default.AutoAwesome)
                            AbilityInfoBox("SECUNDARIA", character.secondaryAbility.name, character.secondaryAbility.description, "${character.secondaryAbility.cooldownSec.toInt()}s · ${character.secondaryAbility.energyCost.toInt()}E", NeonCyan, Icons.Default.Bolt)
                            AbilityInfoBox("DEFINITIVA", character.ultimateAbility.name, character.ultimateAbility.description, "${character.ultimateAbility.cooldownSec.toInt()}s · ${character.ultimateAbility.energyCost.toInt()}E", WarmGold, Icons.Default.AutoAwesome)
                            AbilityInfoBox("PASIVA", character.passiveAbilityName, character.passiveAbilityDesc, "ACTIVA", HoloGreen, Icons.Default.Shield)
                        }
                        InspectTab.PIPELINE -> {
                            PipelineDiagnosticContent(
                                activeModel = activeGlbModel,
                                report = validationReport,
                                reportedClips = reportedClips,
                                activeClip = activeClip,
                                validating = validating,
                                onSelectTestModel = { chosen ->
                                    overrideTestModel = chosen
                                    activeClip = "idle"
                                },
                                onSelectClip = { clip -> activeClip = clip },
                                onRunValidation = {
                                    validating = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            GlbModelCache.getOrDownloadModelUri(context, activeGlbModel)
                                            GlbModelCache.getValidationReport(context, activeGlbModel)
                                        }
                                        validationReport = res
                                        validating = false
                                    }
                                }
                            )
                        }
                    }
                }

                if (onEquipSlot != null) {
                    Button(
                        onClick = onEquipSlot,
                        enabled = !isCurrentlyEquipped,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CtaYellowClean,
                            contentColor = VoidBlack,
                            disabledContainerColor = MatteSurfaceSolid,
                            disabledContentColor = HoloGreen
                        ),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("inspect_equip_btn")
                    ) {
                        Text(if (isCurrentlyEquipped) "EQUIPADO" else "EQUIPAR PERSONAJE", fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

/**
 * Public player profile modal with 360° zoomable 3D character inspection.
 * Never exposes email, passwords, tokens, or precise location.
 */
@Composable
fun PublicPlayerProfileDialog(
    player: PlayerDirectoryEntry,
    isLoading: Boolean,
    isFriend: Boolean,
    isPending: Boolean,
    quality: GraphicsQuality,
    onAddFriend: () -> Unit,
    onInviteDuo: () -> Unit,
    onDismiss: () -> Unit
) {
    val inPreview = LocalInspectionMode.current
    val character = remember(player.selectedCharacterId) { GameCatalog.character(player.characterEnum) }
    val skin = remember(player.selectedSkinId) { GameCatalog.skin(player.selectedSkinId) }
    val weapon = remember(player.selectedWeaponId) { GameCatalog.weapon(player.selectedWeaponId) }

    var yaw by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1.1f) }
    val avatarBitmap = remember(player.avatarBase64) {
        val raw = player.avatarBase64 ?: return@remember null
        runCatching {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
            .testTag("public_profile_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(12.dp))
                .background(MatteSurfaceDark)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: 3D equipped character preview (360° + pinch zoom + buttons)
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VoidBlack)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(10.dp))
            ) {
                if (inPreview) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lobby_station_bg_1798743668793),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Cyber3DLobbyView(
                        character = character,
                        skin = skin,
                        weapon = weapon,
                        yawOffset = yaw,
                        zoom = zoom,
                        quality = quality,
                        shadowsEnabled = true,
                        rainEnabled = false,
                        showCircularPlatform = true,
                        lobbyBgResId = R.drawable.img_lobby_station_bg_1798743668793,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    yaw += pan.x * 0.011f
                                    if (gestureZoom != 1f) {
                                        zoom = (zoom * gestureZoom).coerceIn(0.65f, 1.8f)
                                    }
                                }
                            }
                    )
                }
                Text(
                    "PERSONAJE EQUIPADO · ${character.name}",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = NeonCyan,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidBlack.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(VoidBlack.copy(alpha = 0.76f))
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceIn(0.65f, 1.8f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }
                    Text("${(zoom * 100).toInt()}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceIn(0.65f, 1.8f) }) {
                        Icon(Icons.Default.Add, contentDescription = "Acercar", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Right: Public stats & loadout info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack)
                                .border(1.dp, AccentPurpleA855, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(avatarBitmap.asImageBitmap(), contentDescription = player.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(player.displayName.ifBlank { "Jugador" }, fontSize = 15.sp, fontWeight = FontWeight.Black, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (player.badgeEnums.isNotEmpty()) {
                                    Icon(Icons.Default.Verified, contentDescription = "Verificado", tint = NeonCyan, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                "${player.playerCode.ifBlank { "ID público" }} · NV.${player.effectiveLevel} · ${player.rankTierEnum.label.uppercase()}",
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("public_profile_close_btn")) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextPrimary)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatMiniCard("VICTORIAS", "${player.wins}", HoloGreen, Modifier.weight(1f))
                        StatMiniCard("ELIMIN.", "${player.kills}", WarmGold, Modifier.weight(1f))
                        StatMiniCard("WIN RATE", "${player.winRatePct}%", NeonCyan, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatMiniCard("PARTIDAS", "${player.matchesPlayed}", TextPrimary, Modifier.weight(1f))
                        StatMiniCard("PUNTOS", "${player.rankPoints}", Color(player.rankTierEnum.colorHex), Modifier.weight(1f))
                        StatMiniCard("CLAN", player.clanName.ifBlank { "Sin clan" }, AccentPurpleA855, Modifier.weight(1f))
                    }
                    InfoLine("PERSONAJE", character.name)
                    InfoLine("SKIN EQUIPADA", skin?.name ?: player.selectedSkinId)
                    InfoLine("ARMA EQUIPADA", weapon?.name ?: player.selectedWeaponId)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        isFriend -> {
                            Button(
                                onClick = onInviteDuo,
                                colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("public_profile_invite_duo_btn")
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("INVITAR DÚO", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        isPending -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(disabledContainerColor = MatteSurfaceSolid, disabledContentColor = WarmGold),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("SOLICITUD PENDIENTE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            Button(
                                onClick = onAddFriend,
                                colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("public_profile_add_friend_btn")
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("AGREGAR AMIGO", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MatteSurfaceSolid)
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        Text(value, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.7f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Black, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun AbilityInfoBox(
    tag: String,
    name: String,
    desc: String,
    meta: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(VoidBlack.copy(alpha = 0.65f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Text("$tag · $name", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = accent)
            }
            Text(meta, fontSize = 7.5.sp, color = TextSecondary)
        }
        Text(desc, fontSize = 8.5.sp, color = TextPrimary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PipelineDiagnosticContent(
    activeModel: GlbHeroModel,
    report: GlbValidationReport?,
    reportedClips: List<String>,
    activeClip: String,
    validating: Boolean,
    onSelectTestModel: (GlbHeroModel) -> Unit,
    onSelectClip: (String) -> Unit,
    onRunValidation: () -> Unit
) {
    val spec = remember(activeModel) { GlbAssetRegistry.specFor(activeModel) }
    val clipsToDisplay = remember(reportedClips, report) {
        when {
            reportedClips.isNotEmpty() -> reportedClips
            report != null && report.animationClips.isNotEmpty() -> report.animationClips
            else -> GlbPipelineSpec.REQUIRED_ANIMATION_CLIPS
        }
    }

    Text("PROBAR MODELO GLB REAL (4)", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        GlbHeroModel.entries.forEach { model ->
            val selected = model == activeModel
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (selected) NeonCyan else MatteSurfaceSolid)
                    .border(1.dp, if (selected) NeonCyan else MatteBorderSubtle, RoundedCornerShape(5.dp))
                    .clickable { onSelectTestModel(model) }
                    .padding(horizontal = 7.dp, vertical = 5.dp)
                    .testTag("pipeline_model_${model.id}")
            ) {
                Text(
                    model.fileName.removeSuffix(".glb").replace("_", " "),
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (selected) VoidBlack else TextPrimary,
                    maxLines = 1
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    report == null -> MatteSurfaceSolid
                    report.isValid -> HoloGreen.copy(alpha = 0.14f)
                    else -> Color(0xFFFF5252).copy(alpha = 0.16f)
                }
            )
            .border(
                1.dp,
                when {
                    report == null -> MatteBorderSubtle
                    report.isValid -> HoloGreen.copy(alpha = 0.7f)
                    else -> Color(0xFFFF5252).copy(alpha = 0.75f)
                },
                RoundedCornerShape(6.dp)
            )
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        report == null -> "PENDIENTE DE VALIDAR"
                        report.isValid -> "GLB 2.0 AUTÉNTICO"
                        else -> "VALIDACIÓN FALLIDA"
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    color = when {
                        report == null -> WarmGold
                        report.isValid -> HoloGreen
                        else -> Color(0xFFFF8A8A)
                    }
                )
                Text(
                    text = "v${report?.gltfVersion ?: 2}",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }
            if (report != null) {
                InfoLine("ARCHIVO", "${report.label} · ${"%.2f".format(report.fileSizeMb)} MB")
                InfoLine("GEOMETRÍA", "${report.meshesCount} mallas · ${report.skinsCount} skins · ${report.jointsCount} joints")
                InfoLine("MATERIALES", "${report.materialsCount} mat · ${report.texturesCount} tex · ${report.imagesCount} img")
                InfoLine("ALTURA / PIES", "${"%.3f".format(report.heightMeters)} m · y=${"%.3f".format(report.feetOffsetY)} m")
                InfoLine("CLIPS", "${report.animationClips.size}/${GlbPipelineSpec.REQUIRED_ANIMATION_CLIPS.size} requeridos")
                if (report.extensionsUsed.isNotEmpty()) {
                    Text(
                        "Ext: ${report.extensionsUsed.joinToString(", ")}",
                        fontSize = 7.2.sp,
                        color = TextSecondary
                    )
                }
                if (report.generator.isNotBlank()) {
                    Text("Gen: ${report.generator}", fontSize = 7.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                report.issues.forEach { issue ->
                    Text("• $issue", fontSize = 7.5.sp, color = Color(0xFFFF8A8A))
                }
                report.warnings.forEach { warn ->
                    Text("• $warn", fontSize = 7.5.sp, color = WarmGold)
                }
            } else {
                InfoLine("ESPERADO", "${spec.expectedHeightMeters} m · ${spec.expectedJoints} joints")
                Text("Licencia: ${spec.license}", fontSize = 7.2.sp, color = TextSecondary)
            }
        }
    }

    Button(
        onClick = onRunValidation,
        enabled = !validating,
        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
        modifier = Modifier.fillMaxWidth().height(38.dp).testTag("pipeline_validate_btn")
    ) {
        if (validating) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VoidBlack)
            Spacer(Modifier.width(6.dp))
            Text("VALIDANDO...", fontSize = 9.sp, fontWeight = FontWeight.Black)
        } else {
            Text("VERIFICAR GLB 2.0", fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }

    Text(
        "PROBAR CLIPS (${clipsToDisplay.size})",
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        color = AccentPurpleA855
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        clipsToDisplay.forEach { clip ->
            val playing = clip.equals(activeClip, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (playing) AccentPurpleA855 else VoidBlack.copy(alpha = 0.7f))
                    .border(1.dp, if (playing) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(4.dp))
                    .clickable { onSelectClip(clip) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("pipeline_clip_${clip.lowercase()}")
            ) {
                Text(
                    clip.uppercase(),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (playing) VoidBlack else TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
    Text(
        "Fuente: ${spec.sourceRepo} · ${spec.license}",
        fontSize = 7.sp,
        color = TextSecondary
    )
}

