package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import com.example.R
import com.example.data.model.AbilityDef
import com.example.data.model.CharacterId
import com.example.data.model.CyberRosterCatalog
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.game.CharacterVariantStyles
import com.example.game.Cyber3DLobbyView
import com.example.game.Cyber3DWeaponPreview
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import kotlin.math.abs
import kotlin.math.exp

data class CyberAgentCardDef(
    val agentId: String,
    val displayName: String,
    val codename: String,
    val rarityLabel: String,
    val rarityColorHex: Long,
    val roleLabel: String,
    val description: String,
    val characterId: CharacterId,
    val skinId: String,
    val defaultUnlocked: Boolean = true
)

val CYBER_AGENT_ROSTER: List<CyberAgentCardDef> = listOf(
    CyberAgentCardDef(
        agentId = "ryu",
        displayName = "Ryu",
        codename = "KAEL_RONIN",
        rarityLabel = "ÉPICO",
        rarityColorHex = 0xFFA855F7,
        roleLabel = "Asalto",
        description = "Duelista cibernético ágil con enfoque en flanqueo y precisión.",
        characterId = CharacterId.KUROHA,
        skinId = "kael_ronin",
        defaultUnlocked = true
    ),
    CyberAgentCardDef(
        agentId = "kami",
        displayName = "Kami",
        codename = "NOVA_VALKYRIE",
        rarityLabel = "LEGENDARIO",
        rarityColorHex = 0xFFFACC15,
        roleLabel = "Recon",
        description = "Valkiria táctica especializada en movilidad vertical y escaneo.",
        characterId = CharacterId.AETHERIS,
        skinId = "nova_valkyrie",
        defaultUnlocked = true
    ),
    CyberAgentCardDef(
        agentId = "vex_titan",
        displayName = "Vex Titan",
        codename = "LYRA_ARCHMAGE",
        rarityLabel = "MÍTICO",
        rarityColorHex = 0xFF00E5FF,
        roleLabel = "Soporte",
        description = "Control de zona y defensa blindada para escuadras tácticas.",
        characterId = CharacterId.LUMINA,
        skinId = "lyra_archmage",
        defaultUnlocked = true
    ),
    CyberAgentCardDef(
        agentId = "nyx_drone",
        displayName = "Nyx Drone",
        codename = "SHADE_DEMON",
        rarityLabel = "MÍTICO",
        rarityColorHex = 0xFFEC4899,
        roleLabel = "Sigilo",
        description = "Operador de drones y emboscadas rápidas en corto alcance.",
        characterId = CharacterId.LILITHX,
        skinId = "shade_demon",
        defaultUnlocked = true
    )
)

@Composable
fun CharacterSelectScreen(
    equippedCharacterId: CharacterId,
    equippedWeaponId: String,
    equippedSkinId: String,
    ownedSkins: List<String>,
    equippedGliderId: String = "glider_cyber",
    ownedGliders: List<String> = listOf("glider_cyber"),
    equippedBackpackId: String = "pack_basic",
    ownedBackpacks: List<String> = listOf("pack_basic"),
    equippedPetId: String = "pet_kitsune",
    ownedPets: List<String> = listOf("pet_kitsune"),
    characterWinsMap: Map<String, Long> = emptyMap(),
    onEquip: (CharacterId) -> Unit,
    onEquipSkin: (String) -> Unit,
    onEquipGlider: (String) -> Unit = {},
    onEquipBackpack: (String) -> Unit = {},
    onEquipPet: (String) -> Unit = {},
    onEquipAgent: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val inPreview = LocalInspectionMode.current

    val initialAgentId = remember(equippedCharacterId, equippedSkinId) {
        CYBER_AGENT_ROSTER.firstOrNull { it.skinId == equippedSkinId }?.agentId
            ?: CYBER_AGENT_ROSTER.firstOrNull { it.characterId == equippedCharacterId }?.agentId
            ?: CYBER_AGENT_ROSTER.first().agentId
    }

    val screenCtx = androidx.compose.ui.platform.LocalContext.current
    val rosterPrefs = remember(screenCtx) {
        screenCtx.getSharedPreferences("cyberclub_roster_prefs", android.content.Context.MODE_PRIVATE)
    }
    var equippedSlotId by remember {
        mutableStateOf(
            rosterPrefs.getString("selected_slot_id", null)
                ?: CyberRosterCatalog.availableGlbOnly.firstOrNull { it.skinId == equippedSkinId }?.slotId
                ?: CyberRosterCatalog.availableGlbOnly.first().slotId
        )
    }
    var focusedSlotId by remember(equippedSlotId) { mutableStateOf(equippedSlotId) }

    var equippedAgentId by remember(initialAgentId) { mutableStateOf(initialAgentId) }
    var focusedAgentId by remember(initialAgentId) { mutableStateOf(initialAgentId) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Smooth Y-only 360° drag spin with inertia/damping + pinch zoom (does not modify GLB loader)
    var yaw by remember { mutableFloatStateOf(0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1.15f) }
    var isDraggingModel by remember { mutableStateOf(false) }
    var showAllTwenty by remember { mutableStateOf(true) }

    LaunchedEffect(isDraggingModel) {
        if (isDraggingModel) return@LaunchedEffect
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

    val safeOwnedSkins = remember(ownedSkins) {
        runCatching { GameCatalog.normalizeOwnedSkins(ownedSkins) }
            .getOrElse { listOf(GameCatalog.DEFAULT_SKIN_ID) }
    }

    val focusedSlot = remember(showAllTwenty, focusedSlotId) {
        if (showAllTwenty) CyberRosterCatalog.allTwenty.firstOrNull { it.slotId == focusedSlotId } else null
    }
    val focusedAgent = remember(focusedAgentId) {
        CYBER_AGENT_ROSTER.firstOrNull { it.agentId == focusedAgentId } ?: CYBER_AGENT_ROSTER.first()
    }
    val focusedCharacter = remember(focusedSlot, focusedAgent) {
        GameCatalog.character(focusedSlot?.characterId ?: focusedAgent.characterId)
    }
    val focusedSkin = remember(focusedSlot, focusedAgent) {
        GameCatalog.skin(focusedSlot?.skinId ?: focusedAgent.skinId)
    }
    val focusedVisualStyle = remember(focusedSlot, focusedAgent) {
        if (focusedSlot != null) CharacterVariantStyles.forSlot(focusedSlot.slotId)
        else CharacterVariantStyles.forSlot(
            CyberRosterCatalog.availableGlbOnly.firstOrNull { it.skinId == focusedAgent.skinId }?.slotId
        )
    }
    val focusedPet = remember(equippedPetId) { EvolutionCatalog.pet(equippedPetId) }
    val weapon = remember(equippedWeaponId) { GameCatalog.weapon(equippedWeaponId) }

    val isFocusedUnlocked = remember(focusedSlot, focusedAgent, safeOwnedSkins) {
        if (focusedSlot != null) true
        else focusedAgent.defaultUnlocked || focusedAgent.skinId in safeOwnedSkins
    }
    val isFocusedEquipped = remember(focusedSlot, equippedSlotId, focusedAgent, equippedAgentId) {
        if (focusedSlot != null) focusedSlot.slotId == equippedSlotId
        else focusedAgent.agentId == equippedAgentId
    }

    val heroMastery = remember(focusedCharacter, characterWinsMap) {
        EvolutionCatalog.characterMastery(focusedCharacter, UserProfile(characterWinsMap = characterWinsMap))
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        // Fallback visual mate detrás del modelo 3D en caso de error o vista previa
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0D1A))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_lobby_hangar_bg_1798533159597),
                contentDescription = "Fondo hangar oscuro",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (inPreview) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MatteSurfaceDark)
                            .border(1.5.dp, AccentPurpleA855, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = focusedAgent.displayName, tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                    Text(focusedAgent.displayName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Vista previa central vinculada al modelo .glb activo (sin tocar GLB loader ni rotación Y)
        if (!inPreview) {
            Cyber3DLobbyView(
                character = focusedCharacter,
                skin = focusedSkin,
                weapon = weapon,
                pet = focusedPet,
                lobbyBgResId = R.drawable.img_lobby_hangar_bg_1798533159597,
                yawOffset = yaw,
                zoom = zoom,
                rainEnabled = false,
                showCircularPlatform = true,
                visualStyle = focusedVisualStyle,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            isDraggingModel = true
                            val delta = pan.x * 0.011f
                            yaw += delta
                            yawVelocity = (delta * 38f).coerceIn(-12f, 12f)
                            if (gestureZoom != 1f) {
                                zoom = (zoom * gestureZoom).coerceIn(0.65f, 1.8f)
                            }
                            isDraggingModel = false
                        }
                    }
            )
        }

        // Layout sobrio con padding de seguridad horizontal
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cabecera compacta
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .testTag("back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Text(
                        text = "PERSONAJES",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "· ${focusedAgent.displayName}",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!feedback.isNullOrBlank()) {
                    Text(
                        text = feedback!!,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HoloGreen,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, HoloGreen.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Cuerpo 3 zonas: Lista izquierda compacta | Personaje 3D centro | Ficha + EQUIPAR derecha
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Izquierda: cuadrícula/lista compacta con los 4 agentes (rareza + estado)
                Column(
                    modifier = Modifier
                        .width(178.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showAllTwenty) "ROSTER (20)" else "GLB REALES (4)",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = if (showAllTwenty) "SOLO 4 GLB" else "VER 20",
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(VoidBlack.copy(alpha = 0.7f))
                                .border(0.5.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .clickable { showAllTwenty = !showAllTwenty }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("characters_toggle_roster_btn")
                        )
                    }
                    if (showAllTwenty) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            gridItems(CyberRosterCatalog.sortedByRarity, key = { it.slotId }) { slot ->
                                val rarityColor = Color(slot.rarity.colorHex)
                                val isSlotFocused = slot.slotId == focusedSlotId
                                val isSlotEquipped = slot.slotId == equippedSlotId
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isSlotFocused) MatteSurfaceSolid else VoidBlack.copy(alpha = 0.6f))
                                        .border(
                                            1.dp,
                                            when {
                                                isSlotFocused -> AccentPurpleA855
                                                isSlotEquipped -> HoloGreen
                                                slot.glbAvailable -> rarityColor
                                                else -> Color(slot.accentColorHex).copy(alpha = 0.55f)
                                            },
                                            RoundedCornerShape(7.dp)
                                        )
                                        .clickable {
                                            focusedSlotId = slot.slotId
                                            CYBER_AGENT_ROSTER.firstOrNull { it.skinId == slot.skinId }?.let {
                                                focusedAgentId = it.agentId
                                            }
                                        }
                                        .padding(6.dp)
                                        .testTag("roster_slot_${slot.slotId}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(slot.accentColorHex).copy(alpha = 0.25f))
                                            .border(1.dp, rarityColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (slot.portraitResName == "cyberclub_app_icon_1798649688161") {
                                            Image(
                                                painter = painterResource(id = R.drawable.cyberclub_app_icon_1798649688161),
                                                contentDescription = slot.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            Text(slot.displayName.take(2).uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                                        }
                                    }
                                    Text(slot.displayName, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        when {
                                            isSlotEquipped -> "EQUIPADO"
                                            slot.glbAvailable -> "${slot.rarityLabel} · GLB"
                                            else -> "${slot.rarityLabel} · VAR."
                                        },
                                        fontSize = 6.2.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            isSlotEquipped -> HoloGreen
                                            slot.glbAvailable -> rarityColor
                                            else -> NeonCyan
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        gridItems(CYBER_AGENT_ROSTER, key = { it.agentId }) { agent ->
                            val isFocused = agent.agentId == focusedAgentId
                            val isEquipped = agent.agentId == equippedAgentId
                            val unlocked = agent.defaultUnlocked || agent.skinId in safeOwnedSkins
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isFocused) MatteSurfaceSolid else VoidBlack.copy(alpha = 0.55f))
                                    .border(
                                        1.dp,
                                        when {
                                            isFocused -> AccentPurpleA855
                                            isEquipped -> HoloGreen.copy(alpha = 0.7f)
                                            else -> MatteBorderSubtle
                                        },
                                        RoundedCornerShape(7.dp)
                                    )
                                    .clickable { focusedAgentId = agent.agentId }
                                    .padding(7.dp)
                                    .testTag("character_item_${agent.agentId}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MatteSurfaceDark)
                                        .border(1.dp, Color(agent.rarityColorHex).copy(alpha = 0.8f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (unlocked) {
                                        Icon(Icons.Default.Person, contentDescription = agent.displayName, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = agent.displayName,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = agent.rarityLabel,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(agent.rarityColorHex),
                                    maxLines = 1
                                )
                                Text(
                                    text = when {
                                        isEquipped -> "EQUIPADO"
                                        unlocked -> agent.roleLabel.uppercase()
                                        else -> "BLOQUEADO"
                                    },
                                    fontSize = 6.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isEquipped -> HoloGreen
                                        unlocked -> TextSecondary
                                        else -> TextSecondary.copy(alpha = 0.7f)
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(VoidBlack.copy(alpha = 0.65f))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { zoom = (zoom - 0.15f).coerceIn(0.65f, 1.8f) }, modifier = Modifier.testTag("characters_zoom_out_btn")) {
                            Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                        Text("${(zoom * 100).toInt()}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                        IconButton(onClick = { zoom = (zoom + 0.15f).coerceIn(0.65f, 1.8f) }, modifier = Modifier.testTag("characters_zoom_in_btn")) {
                            Icon(Icons.Default.Add, contentDescription = "Acercar", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { yaw = 0f; yawVelocity = 0f; zoom = 1.15f }, modifier = Modifier.testTag("characters_zoom_reset_btn")) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restablecer", tint = TextSecondary, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = "Arrastra o pellizca para 360° + zoom",
                        fontSize = 7.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Derecha: ficha sobria del agente seleccionado + botón EQUIPAR (#facc15)
                Column(
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = focusedSlot?.displayName ?: focusedAgent.displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = focusedSlot?.rarityLabel ?: focusedAgent.rarityLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(focusedSlot?.rarity?.colorHex ?: focusedAgent.rarityColorHex),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, Color(focusedSlot?.rarity?.colorHex ?: focusedAgent.rarityColorHex).copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = "${focusedSlot?.roleLabel ?: focusedAgent.roleLabel} · Maestría ${heroMastery.tierLabel} (${heroMastery.wins}/${heroMastery.nextTierWins})",
                            fontSize = 9.5.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = focusedSlot?.description ?: focusedAgent.description,
                            fontSize = 10.sp,
                            color = TextPrimary
                        )
                        if (focusedSlot != null) {
                            Text(
                                text = if (focusedSlot.glbAvailable) "GLB original: ${focusedSlot.baseGlbFileName} · 11 clips"
                                else "Base GLB: ${focusedSlot.baseGlbFileName} (11 clips) · ${focusedSlot.appearanceNote}",
                                fontSize = 8.2.sp,
                                color = if (focusedSlot.glbAvailable) HoloGreen else NeonCyan
                            )
                        }

                        AbilityCard("PRINCIPAL", focusedCharacter.primaryAbility, AccentPurpleA855, Icons.Default.AutoAwesome)
                        AbilityCard("SECUNDARIA", focusedCharacter.secondaryAbility, AccentPurple9333, Icons.Default.Bolt)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MatteSurfaceSolid)
                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(13.dp))
                                    Text("PASIVA · ${focusedCharacter.passiveAbilityName}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Text(focusedCharacter.passiveAbilityDesc, fontSize = 8.5.sp, color = TextSecondary)
                            }
                        }
                    }

                    // Único botón amarillo #facc15: EQUIPAR (actualiza equippedAgentId + dispara único callback onEquipAgent)
                    Button(
                        onClick = {
                            val activeSlot = focusedSlot
                            if (activeSlot != null) {
                                equippedSlotId = activeSlot.slotId
                                rosterPrefs.edit().putString("selected_slot_id", activeSlot.slotId).apply()
                                onEquip(activeSlot.characterId)
                                onEquipSkin(activeSlot.skinId)
                                CYBER_AGENT_ROSTER.firstOrNull { it.skinId == activeSlot.skinId }?.let {
                                    equippedAgentId = it.agentId
                                }
                                feedback = if (activeSlot.glbAvailable) {
                                    "${activeSlot.displayName} equipado (GLB original)."
                                } else {
                                    "${activeSlot.displayName} equipado (variante sobre ${activeSlot.baseGlbFileName})."
                                }
                                return@Button
                            }
                            if (!isFocusedUnlocked) {
                                feedback = "${focusedAgent.displayName} está bloqueado."
                                return@Button
                            }
                            if (isFocusedEquipped) return@Button
                            equippedAgentId = focusedAgent.agentId
                            if (onEquipAgent != null) {
                                onEquipAgent(focusedAgent.agentId)
                            } else {
                                onEquip(focusedAgent.characterId)
                                onEquipSkin(focusedAgent.skinId)
                            }
                            feedback = "${focusedAgent.displayName} equipado."
                        },
                        enabled = isFocusedUnlocked && !isFocusedEquipped,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CtaYellowClean,
                            contentColor = VoidBlack,
                            disabledContainerColor = MatteSurfaceSolid,
                            disabledContentColor = if (isFocusedEquipped) HoloGreen else TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("equip_character_button")
                    ) {
                        Text(
                            text = when {
                                isFocusedEquipped -> "EQUIPADO"
                                !isFocusedUnlocked -> "BLOQUEADO"
                                else -> "EQUIPAR"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AbilityCard(tag: String, def: AbilityDef, accent: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBlack.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(7.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                    Text("$tag: ${def.name}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                }
                Text("${def.cooldownSec.toInt()}s · ${def.energyCost.toInt()}E", fontSize = 9.sp, color = TextSecondary)
            }
            Text(def.description, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
    }
}

@Composable
fun ArmoryScreen(
    equippedWeaponId: String,
    ownedWeapons: List<String>,
    equippedAttachments: List<String> = emptyList(),
    ownedAttachments: List<String> = emptyList(),
    weaponKillsMap: Map<String, Long> = emptyMap(),
    onEquipWeapon: (String) -> Unit,
    onToggleAttachment: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var focusedId by remember { mutableStateOf(equippedWeaponId) }
    var inspectYaw by remember(focusedId) { mutableFloatStateOf(0f) }
    var inspectPitch by remember(focusedId) { mutableFloatStateOf(0f) }
    var inspectZoom by remember(focusedId) { mutableFloatStateOf(1.05f) }
    var autoRotate by remember { mutableStateOf(true) }
    var selectedFinishColor by remember(focusedId) { mutableStateOf<Long?>(null) }

    val baseFocused = remember(focusedId, equippedAttachments) {
        GameCatalog.applyAttachments(GameCatalog.weapon(focusedId), equippedAttachments)
    }
    val focused = remember(baseFocused, selectedFinishColor) {
        val overrideColor = selectedFinishColor
        if (overrideColor != null) baseFocused.copy(accentColor = overrideColor) else baseFocused
    }
    val mastery = remember(baseFocused, weaponKillsMap) {
        EvolutionCatalog.weaponMastery(baseFocused, UserProfile(weaponKillsMap = weaponKillsMap))
    }
    val isOwned = ownedWeapons.isEmpty() || ownedWeapons.contains(focused.id) || focused.id == "pulse_pistol"
    val weaponFinishes = remember {
        listOf(
            "Base" to null,
            "Cian" to 0xFF00E5FFL,
            "Carmesí" to 0xFFF43F5EL,
            "Oro" to 0xFFFACC15L,
            "Púrpura" to 0xFFA855F7L,
            "Esmeralda" to 0xFF10B981L
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CutCornerShape(6.dp)).background(PanelGlass).testTag("back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
            }
            Text("ARMERÍA V4.0 · ACCESORIOS, CUERPO A CUERPO Y GRANADAS", style = MaterialTheme.typography.headlineMedium, color = NeonMagenta)
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(
                modifier = Modifier.width(210.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(GameCatalog.weapons) { w ->
                    val isFocused = w.id == focusedId
                    val isEquipped = w.id == equippedWeaponId
                    val iconRes = weaponSilhouetteIcon(w.category)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .background(if (isFocused) MatteSurfaceSolid else MatteSurfaceDark)
                            .border(1.dp, if (isFocused) AccentPurpleA855 else MatteBorderSubtle, CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .clickable { focusedId = w.id }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .testTag("weapon_item_${w.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(VoidBlack.copy(alpha = 0.65f))
                                    .border(0.5.dp, if (isFocused) Color(w.accentColor).copy(alpha = 0.6f) else MatteBorderSubtle, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = w.name,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                        if (isFocused) TextPrimary else Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.size(width = 34.dp, height = 22.dp)
                                )
                            }
                            Column {
                                Text(w.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(w.category.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = if (isFocused) Color(w.accentColor) else TextSecondary, maxLines = 1)
                            }
                        }
                        if (isEquipped) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Equipada", tint = HoloGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    .border(1.dp, Color(focused.accentColor).copy(alpha = 0.55f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    .pointerInput(focusedId) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            autoRotate = false
                            inspectYaw += pan.x * 0.014f
                            inspectPitch = (inspectPitch + pan.y * 0.008f).coerceIn(-0.85f, 0.85f)
                            if (gestureZoom != 1f) {
                                inspectZoom = (inspectZoom * gestureZoom).coerceIn(0.65f, 2.0f)
                            }
                        }
                    }
            ) {
                Cyber3DWeaponPreview(
                    weapon = focused,
                    yawOffset = inspectYaw,
                    pitchOffset = inspectPitch,
                    zoom = inspectZoom,
                    autoRotate = autoRotate,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${focused.category.label.uppercase()} · ${focused.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(focused.accentColor)
                    )
                    Text(
                        text = "360° + ZOOM",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(VoidBlack.copy(alpha = 0.72f))
                            .border(0.5.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                // Bottom 360° inspection controls + weapon skin/finish swatches
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(VoidBlack.copy(alpha = 0.74f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SKIN:", fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = TextSecondary)
                        weaponFinishes.forEach { (label, hex) ->
                            val selected = selectedFinishColor == hex
                            val swatch = if (hex != null) Color(hex) else Color(baseFocused.accentColor)
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) swatch.copy(alpha = 0.28f) else MatteSurfaceDark)
                                    .border(1.dp, if (selected) swatch else MatteBorderSubtle, RoundedCornerShape(4.dp))
                                    .clickable { selectedFinishColor = hex }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .testTag("weapon_skin_${label.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Text(label, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = if (selected) TextPrimary else TextSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { inspectZoom = (inspectZoom - 0.15f).coerceIn(0.65f, 2.0f) },
                                modifier = Modifier.testTag("weapon_zoom_out_btn")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Alejar arma", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                            Text("${(inspectZoom * 100).toInt()}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                            IconButton(
                                onClick = { inspectZoom = (inspectZoom + 0.15f).coerceIn(0.65f, 2.0f) },
                                modifier = Modifier.testTag("weapon_zoom_in_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Acercar arma", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (autoRotate) AccentPurpleA855 else MatteSurfaceDark)
                                    .border(1.dp, if (autoRotate) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(4.dp))
                                    .clickable { autoRotate = !autoRotate }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                                    .testTag("weapon_autorotate_btn")
                            ) {
                                Text(
                                    if (autoRotate) "AUTO: ON" else "AUTO: OFF",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (autoRotate) VoidBlack else TextPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    inspectYaw = 0f
                                    inspectPitch = 0f
                                    inspectZoom = 1.05f
                                    autoRotate = true
                                },
                                modifier = Modifier.testTag("weapon_reset_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Restablecer vista", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                modifier = Modifier
                    .width(240.dp)
                    .border(1.dp, Color(focused.accentColor), CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(focused.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    StatBar("DAÑO", focused.damage * focused.pellets, 100, Color(focused.accentColor))
                    StatBar("ALCANCE", focused.range.toInt(), 110, NeonCyan)
                    StatBar("CADENCIA", (focused.fireRateRps * 10).toInt(), 110, ElectricViolet)
                    StatBar("MUNICIÓN", focused.magSize, 36, WarmGold)
                    StatBar("MAESTRÍA · ${mastery.tierLabel.uppercase()} (${mastery.kills}/${mastery.nextTierKills})", (mastery.progress * 100).toInt(), 100, HoloGreen)
                    Text(
                        text = "Recarga: ${focused.reloadSec}s · Reserva: ${focused.reserveAmmo} · Retroceso: ${"%.1f".format(focused.recoilDeg)}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text("ACCESORIOS TÁCTICOS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        GameCatalog.attachments.forEach { att ->
                            val active = att.id in equippedAttachments
                            val unlocked = ownedAttachments.isEmpty() || att.id in ownedAttachments
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) NeonCyan.copy(alpha = 0.25f) else VoidBlack.copy(alpha = 0.55f))
                                    .border(1.dp, if (active) NeonCyan else TextSecondary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable(enabled = unlocked) { onToggleAttachment(att.id) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            ) {
                                Text(att.name, fontSize = 9.sp, color = if (active) NeonCyan else TextPrimary)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { onEquipWeapon(focused.id) },
                        enabled = isOwned && focused.id != equippedWeaponId,
                        shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(focused.accentColor), contentColor = VoidBlack),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("equip_weapon_button")
                    ) {
                        val label = when {
                            !isOwned && focused.id in setOf("aegis_rifle", "eclipse_smg") -> "EN LUCK ROYALE"
                            !isOwned -> "DESBLOQUEAR EN TIENDA"
                            focused.id == equippedWeaponId -> "EQUIPADA"
                            else -> "EQUIPAR ARMA"
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Int, max: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value.toString(), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        LinearProgressIndicator(
            progress = { (value.toFloat() / max.toFloat()).coerceIn(0f, 1f) },
            color = color,
            trackColor = VoidBlack,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
    }
}

private fun weaponSilhouetteIcon(category: com.example.data.model.WeaponCategory): Int = when (category) {
    com.example.data.model.WeaponCategory.PISTOL -> R.drawable.ic_weapon_pistol
    com.example.data.model.WeaponCategory.SMG -> R.drawable.ic_weapon_smg
    com.example.data.model.WeaponCategory.SHOTGUN -> R.drawable.ic_weapon_shotgun
    com.example.data.model.WeaponCategory.ASSAULT_RIFLE -> R.drawable.ic_weapon_rifle
    com.example.data.model.WeaponCategory.SNIPER -> R.drawable.ic_weapon_sniper
    com.example.data.model.WeaponCategory.SPECIAL -> R.drawable.ic_weapon_railgun
    com.example.data.model.WeaponCategory.MELEE -> R.drawable.ic_weapon_katana
    com.example.data.model.WeaponCategory.GRENADE -> R.drawable.ic_weapon_grenade
}
