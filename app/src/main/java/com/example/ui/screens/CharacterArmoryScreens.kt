package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import com.example.R
import com.example.data.model.AbilityDef
import com.example.data.model.CharacterId
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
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

    var equippedAgentId by remember(initialAgentId) { mutableStateOf(initialAgentId) }
    var focusedAgentId by remember(initialAgentId) { mutableStateOf(initialAgentId) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Smooth Y-only 360° drag spin with inertia/damping (does not modify GLB loader)
    var yaw by remember { mutableFloatStateOf(0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var isDraggingModel by remember { mutableStateOf(false) }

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

    val focusedAgent = remember(focusedAgentId) {
        CYBER_AGENT_ROSTER.firstOrNull { it.agentId == focusedAgentId } ?: CYBER_AGENT_ROSTER.first()
    }
    val focusedCharacter = remember(focusedAgent) { GameCatalog.character(focusedAgent.characterId) }
    val focusedSkin = remember(focusedAgent) { GameCatalog.skin(focusedAgent.skinId) }
    val focusedPet = remember(equippedPetId) { EvolutionCatalog.pet(equippedPetId) }
    val weapon = remember(equippedWeaponId) { GameCatalog.weapon(equippedWeaponId) }

    val isFocusedUnlocked = remember(focusedAgent, safeOwnedSkins) {
        focusedAgent.defaultUnlocked || focusedAgent.skinId in safeOwnedSkins
    }
    val isFocusedEquipped = focusedAgent.agentId == equippedAgentId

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
                zoom = 1.15f,
                rainEnabled = false,
                showCircularPlatform = true,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDraggingModel = true
                                yawVelocity = 0f
                            },
                            onDragEnd = { isDraggingModel = false },
                            onDragCancel = { isDraggingModel = false },
                            onHorizontalDrag = { _, dx ->
                                val delta = dx * 0.011f
                                yaw += delta
                                yawVelocity = (delta * 52f).coerceIn(-12f, 12f)
                            }
                        )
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
                    Text(
                        text = "AGENTES (${CYBER_AGENT_ROSTER.size})",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondary
                    )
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
                    Text(
                        text = "Arrastra al centro para girar 360°",
                        fontSize = 8.sp,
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
                                text = focusedAgent.displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = focusedAgent.rarityLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(focusedAgent.rarityColorHex),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, Color(focusedAgent.rarityColorHex).copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = "${focusedAgent.roleLabel} · Maestría ${heroMastery.tierLabel} (${heroMastery.wins}/${heroMastery.nextTierWins})",
                            fontSize = 9.5.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = focusedAgent.description,
                            fontSize = 10.sp,
                            color = TextPrimary
                        )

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
    val focused = remember(focusedId, equippedAttachments) {
        GameCatalog.applyAttachments(GameCatalog.weapon(focusedId), equippedAttachments)
    }
    val mastery = remember(focused, weaponKillsMap) {
        EvolutionCatalog.weaponMastery(focused, UserProfile(weaponKillsMap = weaponKillsMap))
    }
    val isOwned = ownedWeapons.isEmpty() || ownedWeapons.contains(focused.id) || focused.id == "pulse_pistol"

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
            ) {
                Cyber3DWeaponPreview(weapon = focused, modifier = Modifier.fillMaxSize())
                Text(
                    text = "${focused.category.label.uppercase()} · ${focused.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(focused.accentColor),
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                )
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
