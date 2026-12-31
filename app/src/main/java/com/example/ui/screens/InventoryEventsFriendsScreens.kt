package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DuoPartner
import com.example.data.model.EvolutionCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.GameCatalog
import com.example.data.model.GameEvent
import com.example.data.model.MatchHistoryRecord
import com.example.data.model.MatchInvite
import com.example.data.model.PlayerDirectoryEntry
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.delay
import com.example.data.model.SeasonMission
import com.example.data.model.UserProfile
import com.example.ui.components.BadgeRow
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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

private enum class InvCategory(val label: String, val icon: ImageVector) {
    WEAPONS("ARMAS", Icons.Default.Shield),
    GEAR("EQUIPO", Icons.Default.Inventory2),
    PETS("MASCOTAS", Icons.Default.Pets),
    EMOTES("EMOTES", Icons.Default.SentimentSatisfiedAlt),
    BANNERS("BANNERS", Icons.Default.Image)
}

private enum class GearKind { SKIN, GLIDER, BACKPACK, ACCESSORY }

private data class InvCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val count: Int = 1,
    val equipped: Boolean = false,
    val equippable: Boolean = true,
    val gearKind: GearKind? = null,
    val icon: ImageVector? = null,
    val thumbnailResId: Int? = null
)

@Composable
fun InventoryScreen(
    profile: UserProfile?,
    history: List<MatchHistoryRecord>,
    onEquipSkin: (String) -> Unit,
    onEquipEmote: (String) -> Unit,
    onEquipPet: (String) -> Unit = {},
    onEquipWeapon: (String) -> Unit = {},
    onEquipBanner: (String) -> Unit = {},
    onEquipGlider: (String) -> Unit = {},
    onEquipBackpack: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var cat by remember { mutableStateOf(InvCategory.WEAPONS) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Safe local equipped state synchronized from profile/Firestore
    var eqWeapon by remember(profile?.selectedWeaponId) {
        mutableStateOf(profile?.selectedWeaponId?.takeIf { it.isNotBlank() } ?: GameCatalog.weapons.first().id)
    }
    var eqSkin by remember(profile?.selectedSkinId) {
        mutableStateOf(GameCatalog.normalizeSkinId(profile?.selectedSkinId))
    }
    var eqGlider by remember(profile?.selectedGliderId) {
        mutableStateOf(profile?.selectedGliderId?.takeIf { it.isNotBlank() } ?: "glider_cyber")
    }
    var eqBackpack by remember(profile?.selectedBackpackId) {
        mutableStateOf(profile?.selectedBackpackId?.takeIf { it.isNotBlank() } ?: "pack_basic")
    }
    var eqPet by remember(profile?.selectedPetId) {
        mutableStateOf(profile?.selectedPetId?.takeIf { it.isNotBlank() } ?: "pet_kitsune")
    }
    var eqEmote by remember(profile?.selectedEmoteId) {
        mutableStateOf(profile?.selectedEmoteId?.takeIf { it.isNotBlank() } ?: "wave_neon")
    }
    var eqBanner by remember(profile?.selectedFrameId) {
        mutableStateOf(profile?.selectedFrameId?.takeIf { it.isNotBlank() } ?: "frame_neon_cyan")
    }

    // Safe fallback if Firestore/repo returns empty or corrupt lists
    val weaponsItems = remember(profile?.ownedWeapons, eqWeapon) {
        runCatching {
            val raw = profile?.ownedWeapons.orEmpty().filter { it.isNotBlank() }.distinct()
            val ids = if (raw.isEmpty()) GameCatalog.weapons.take(4).map { it.id } else raw
            ids.map { wid ->
                val w = GameCatalog.weapon(wid)
                InvCardItem(
                    id = w.id,
                    title = w.name,
                    subtitle = w.category.label,
                    count = 1,
                    equipped = w.id == eqWeapon,
                    icon = Icons.Default.Shield
                )
            }
        }.getOrElse { emptyList() }
    }

    val petsItems = remember(profile?.ownedPets, eqPet) {
        runCatching {
            val raw = profile?.ownedPets.orEmpty().filter { it.isNotBlank() }.distinct()
            val ids = if (raw.isEmpty()) listOf("pet_kitsune") else raw
            ids.map { pid ->
                val p = EvolutionCatalog.pet(pid)
                InvCardItem(
                    id = p.id,
                    title = p.name,
                    subtitle = p.rarity.label,
                    count = 1,
                    equipped = p.id == eqPet,
                    icon = Icons.Default.Pets
                )
            }
        }.getOrElse { emptyList() }
    }

    val emotesItems = remember(profile?.ownedEmotes, eqEmote) {
        runCatching {
            val raw = profile?.ownedEmotes.orEmpty().filter { it.isNotBlank() }.distinct()
            val ids = if (raw.isEmpty()) listOf("wave_neon") else raw
            ids.map { eid ->
                val label = GameCatalog.emotesCatalog.firstOrNull { it.first == eid }?.second ?: eid
                InvCardItem(
                    id = eid,
                    title = label,
                    subtitle = "Emote",
                    count = 1,
                    equipped = eid == eqEmote,
                    icon = Icons.Default.SentimentSatisfiedAlt
                )
            }
        }.getOrElse { emptyList() }
    }

    val gearItems = remember(
        profile?.ownedSkins,
        profile?.ownedGliders,
        profile?.ownedBackpacks,
        profile?.ownedAccessories,
        eqSkin,
        eqGlider,
        eqBackpack
    ) {
        runCatching {
            val skinItems = GameCatalog.normalizeOwnedSkins(profile?.ownedSkins.orEmpty()).map { sid ->
                val s = GameCatalog.skin(sid)
                InvCardItem(
                    id = "skin_${s.id}",
                    title = s.name,
                    subtitle = "Skin 3D · ${s.rarity.label}",
                    equipped = s.id == eqSkin,
                    equippable = true,
                    gearKind = GearKind.SKIN,
                    icon = Icons.Default.Inventory2
                )
            }
            val gliderIds = profile?.ownedGliders.orEmpty().ifEmpty { listOf("glider_cyber") }.distinct()
            val gliderItems = gliderIds.map { gid ->
                val g = GameCatalog.glider(gid)
                InvCardItem(
                    id = "glider_${g.id}",
                    title = g.name,
                    subtitle = "Planeador · ${g.rarity.label}",
                    equipped = g.id == eqGlider,
                    equippable = true,
                    gearKind = GearKind.GLIDER,
                    icon = Icons.Default.Shield
                )
            }
            val packIds = profile?.ownedBackpacks.orEmpty().ifEmpty { listOf("pack_basic") }.distinct()
            val packItems = packIds.map { pid ->
                val name = GameCatalog.accessoriesCatalog.firstOrNull { it.first == pid }?.second ?: pid
                InvCardItem(
                    id = "pack_$pid",
                    title = name,
                    subtitle = "Mochila",
                    equipped = pid == eqBackpack,
                    equippable = true,
                    gearKind = GearKind.BACKPACK,
                    icon = Icons.Default.Inventory2
                )
            }
            val accIds = profile?.ownedAccessories.orEmpty().distinct()
            val accItems = accIds.map { aid ->
                val name = GameCatalog.accessoriesCatalog.firstOrNull { it.first == aid }?.second ?: aid
                InvCardItem(
                    id = "acc_$aid",
                    title = name,
                    subtitle = "Accesorio",
                    equipped = true,
                    equippable = false,
                    gearKind = GearKind.ACCESSORY,
                    icon = Icons.Default.Inventory2
                )
            }
            skinItems + gliderItems + packItems + accItems
        }.getOrElse { emptyList() }
    }

    val bannersItems = remember(profile?.unlockedFrames, eqBanner) {
        runCatching {
            val bannerArt = listOf(
                R.drawable.img_season7_banner_1798520451688,
                R.drawable.img_event_cyber_banner_1798149495750,
                R.drawable.img_lobby_hangar_bg_1798533159597,
                R.drawable.img_login_moon_city_1798520452283
            )
            val raw = profile?.unlockedFrames.orEmpty().filter { it.isNotBlank() }.distinct()
            val ids = if (raw.isEmpty()) listOf("frame_neon_cyan") else raw
            ids.mapIndexed { idx, fid ->
                val f = EvolutionCatalog.frame(fid)
                val thumb = when (f.id) {
                    "frame_lunar_moon" -> R.drawable.img_login_moon_city_1798520452283
                    "frame_golden_eclipse" -> R.drawable.img_event_cyber_banner_1798149495750
                    else -> bannerArt[idx % bannerArt.size]
                }
                InvCardItem(
                    id = f.id,
                    title = f.name,
                    subtitle = "Banner · Marco",
                    count = 1,
                    equipped = f.id == eqBanner,
                    thumbnailResId = thumb
                )
            }
        }.getOrElse { emptyList() }
    }

    val activeItems = when (cat) {
        InvCategory.WEAPONS -> weaponsItems
        InvCategory.GEAR -> gearItems
        InvCategory.PETS -> petsItems
        InvCategory.EMOTES -> emotesItems
        InvCategory.BANNERS -> bannersItems
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1426), Color(0xFF0F0D1A), VoidBlack)
                    )
                )
        )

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = "INVENTARIO",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextPrimary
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

            // Pestañas superiores limpias distribuidas sin desbordes en horizontal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InvCategory.entries.forEach { c ->
                    val sel = c == cat
                    val count = when (c) {
                        InvCategory.WEAPONS -> weaponsItems.size
                        InvCategory.GEAR -> gearItems.size
                        InvCategory.PETS -> petsItems.size
                        InvCategory.EMOTES -> emotesItems.size
                        InvCategory.BANNERS -> bannersItems.size
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) MatteSurfaceSolid else MatteSurfaceDark)
                            .border(1.dp, if (sel) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { cat = c }
                            .padding(horizontal = 8.dp)
                            .testTag("inventory_tab_${c.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            c.icon,
                            contentDescription = c.label,
                            tint = if (sel) AccentPurpleA855 else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${c.label} ($count)",
                            fontSize = 9.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Grilla sobria de tarjetas con icono/miniatura, contador y estado Equipado / EQUIPAR (#facc15)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MatteSurfaceDark)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                if (activeItems.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(30.dp))
                        Text("No hay elementos disponibles en esta categoría.", fontSize = 11.sp, color = TextSecondary)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gridItems(activeItems, key = { "${cat.name}_${it.id}" }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(
                                        1.dp,
                                        if (item.equipped) AccentPurpleA855 else MatteBorderSubtle,
                                        RoundedCornerShape(7.dp)
                                    )
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Miniatura / icono + contador
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MatteSurfaceDark)
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.thumbnailResId != null) {
                                        Image(
                                            painter = painterResource(id = item.thumbnailResId),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            item.icon ?: Icons.Default.Inventory2,
                                            contentDescription = item.title,
                                            tint = if (item.equipped) AccentPurpleA855 else TextSecondary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = "x${item.count}",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(VoidBlack.copy(alpha = 0.8f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        fontSize = 8.5.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Estado "Equipado" o botón amarillo EQUIPAR (#facc15)
                                if (item.equipped || !item.equippable) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MatteSurfaceDark)
                                            .border(1.dp, HoloGreen.copy(alpha = 0.65f), RoundedCornerShape(5.dp)),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Equipado", tint = HoloGreen, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (item.equippable) "Equipado" else "Desbloqueado",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HoloGreen
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(CtaYellowClean)
                                            .clickable {
                                                when (cat) {
                                                    InvCategory.WEAPONS -> {
                                                        eqWeapon = item.id
                                                        onEquipWeapon(item.id)
                                                    }
                                                    InvCategory.GEAR -> {
                                                        when (item.gearKind) {
                                                            GearKind.SKIN -> {
                                                                val sid = item.id.removePrefix("skin_")
                                                                eqSkin = sid
                                                                onEquipSkin(sid)
                                                            }
                                                            GearKind.GLIDER -> {
                                                                val gid = item.id.removePrefix("glider_")
                                                                eqGlider = gid
                                                                onEquipGlider(gid)
                                                            }
                                                            GearKind.BACKPACK -> {
                                                                val pid = item.id.removePrefix("pack_")
                                                                eqBackpack = pid
                                                                onEquipBackpack(pid)
                                                            }
                                                            else -> Unit
                                                        }
                                                    }
                                                    InvCategory.PETS -> {
                                                        eqPet = item.id
                                                        onEquipPet(item.id)
                                                    }
                                                    InvCategory.EMOTES -> {
                                                        eqEmote = item.id
                                                        onEquipEmote(item.id)
                                                    }
                                                    InvCategory.BANNERS -> {
                                                        eqBanner = item.id
                                                        onEquipBanner(item.id)
                                                    }
                                                }
                                                feedback = "${item.title} equipado."
                                            }
                                            .testTag("inventory_equip_${item.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("EQUIPAR", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = VoidBlack)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventsScreen(
    events: List<GameEvent>,
    missions: List<SeasonMission>,
    claimedEventIds: Set<String> = emptySet(),
    onClaimEvent: ((eventId: String, onDone: (String) -> Unit) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_event_cyber_banner_1798149495750) else null

    val fallbackEvents = remember {
        listOf(
            GameEvent(id = "ev_season_neon", title = "Temporada CyberClub", subtitle = "Completa partidas y canjea recompensas exclusivas."),
            GameEvent(id = "ev_daily_ops", title = "Operación Diaria", subtitle = "Juega 1 partida para desbloquear el bono del día."),
            GameEvent(id = "ev_weekend_boost", title = "Fin de Semana x2", subtitle = "Doble XP de Pase en modos clasificatorios.")
        )
    }
    val safeEvents = remember(events) {
        events.filter { it.title.isNotBlank() }.ifEmpty { fallbackEvents }
    }

    var selectedEventId by remember(safeEvents) { mutableStateOf(safeEvents.first().id) }
    var localClaimed by remember(claimedEventIds) { mutableStateOf(claimedEventIds) }
    var claimInFlight by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Cuenta regresiva en vivo (1s tick) para el banner destacado
    var remainingSec by remember { mutableLongStateOf(3L * 86400L + 14L * 3600L + 22L * 60L) }
    LaunchedEffect(Unit) {
        while (remainingSec > 0L) {
            delay(1000L)
            remainingSec = (remainingSec - 1L).coerceAtLeast(0L)
        }
    }
    val days = remainingSec / 86400L
    val hrs = (remainingSec % 86400L) / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val countdownLabel = String.format("%dd %02d:%02d:%02d", days, hrs, mins, secs)

    val activeEvent = safeEvents.firstOrNull { it.id == selectedEventId } ?: safeEvents.first()

    fun handleClaim(id: String, title: String) {
        if (id in localClaimed || claimInFlight == id) return
        claimInFlight = id
        if (onClaimEvent != null) {
            onClaimEvent(id) { msg ->
                claimInFlight = null
                localClaimed = localClaimed + id
                feedback = msg
            }
        } else {
            claimInFlight = null
            localClaimed = localClaimed + id
            feedback = "Recompensa '$title' reclamada."
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1426), Color(0xFF0F0D1A), VoidBlack)
                    )
                )
        )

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = "EVENTOS",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextPrimary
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

            // Cuerpo 2 zonas: lista lateral de eventos activos + banner destacado con cuenta regresiva y canjeables
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Izquierda: eventos activos
                Column(
                    modifier = Modifier
                        .width(172.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                        .padding(6.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "ACTIVOS (${safeEvents.size})",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    safeEvents.forEach { ev ->
                        val active = ev.id == activeEvent.id
                        val claimed = ev.id in localClaimed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MatteSurfaceSolid else Color.Transparent)
                                .border(1.dp, if (active) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                                .clickable { selectedEventId = ev.id }
                                .testTag("event_tab_${ev.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(42.dp)
                                    .background(if (active) AccentPurpleA855 else Color.Transparent)
                            )
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(ev.title, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (active) TextPrimary else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (claimed) "RECLAMADO" else "DISPONIBLE",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (claimed) HoloGreen else AccentPurpleA855
                                )
                            }
                        }
                    }
                }

                // Derecha: banner destacado con cuenta regresiva + tarjetas de canje/reclamo
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AccentPurple9333, RoundedCornerShape(8.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_event_cyber_banner_1798149495750,
                                contentDescription = activeEvent.title,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(VoidBlack.copy(alpha = 0.90f), VoidBlack.copy(alpha = 0.35f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.align(Alignment.CenterStart).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "TERMINA EN $countdownLabel",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CtaYellowClean,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(VoidBlack.copy(alpha = 0.78f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Text(activeEvent.title.uppercase(), fontSize = 15.sp, fontWeight = FontWeight.Black, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(activeEvent.subtitle, fontSize = 9.5.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            val evClaimed = activeEvent.id in localClaimed
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (evClaimed) MatteSurfaceSolid else CtaYellowClean)
                                    .border(1.dp, if (evClaimed) HoloGreen else CtaYellowClean, RoundedCornerShape(5.dp))
                                    .clickable(enabled = !evClaimed && claimInFlight != activeEvent.id) {
                                        handleClaim(activeEvent.id, activeEvent.title)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("event_claim_featured_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (evClaimed) "RECLAMADO" else "CANJEAR",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (evClaimed) HoloGreen else VoidBlack
                                )
                            }
                        }
                    }

                    item {
                        Text("RECOMPENSAS Y MISIONES (${missions.size})", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = TextSecondary)
                    }

                    if (missions.isEmpty()) {
                        item {
                            Text("No hay misiones activas en este momento.", fontSize = 10.sp, color = TextSecondary)
                        }
                    } else {
                        items(missions, key = { it.id }) { m ->
                            val claimed = m.id in localClaimed
                            val ready = m.progress >= m.goal
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, if (claimed) HoloGreen.copy(alpha = 0.6f) else MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${if (m.isDaily) "DIARIA · " else "SEMANAL · "}${m.title}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(m.description, fontSize = 8.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    LinearProgressIndicator(
                                        progress = { (m.progress.toFloat() / m.goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                        color = if (claimed) HoloGreen else AccentPurpleA855,
                                        trackColor = VoidBlack,
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                    )
                                    Text("${m.progress}/${m.goal} · +${m.rewardCoins}M / +${m.rewardDiamonds}◆", fontSize = 8.sp, color = TextSecondary)
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (claimed || !ready) MatteSurfaceDark else CtaYellowClean)
                                        .border(
                                            1.dp,
                                            when {
                                                claimed -> HoloGreen
                                                ready -> CtaYellowClean
                                                else -> MatteBorderSubtle
                                            },
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable(enabled = ready && !claimed && claimInFlight != m.id) {
                                            handleClaim(m.id, m.title)
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("event_claim_${m.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (claimed) "RECLAMADO" else if (ready) "RECLAMAR" else "DISPONIBLE",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            claimed -> HoloGreen
                                            ready -> VoidBlack
                                            else -> TextSecondary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class FriendsTab(val label: String) {
    ACCEPTED("ACEPTADOS"),
    DISCOVER("DESCUBRIR"),
    REQUESTS("SOLICITUDES")
}

@Composable
fun FriendsRoadmapScreen(
    friends: List<FriendEntry>,
    searchResults: List<PlayerDirectoryEntry>,
    onSearch: (String) -> Unit,
    onAddFriend: (PlayerDirectoryEntry, (String) -> Unit) -> Unit,
    onAcceptFriend: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onBack: () -> Unit,
    pendingInvites: List<MatchInvite> = emptyList(),
    duoPartner: DuoPartner? = null,
    onInviteFriendToDuo: (FriendEntry, (String) -> Unit) -> Unit = { _, _ -> },
    onAcceptInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> },
    onDeclineInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> },
    discoverHasMore: Boolean = false,
    discoverLoading: Boolean = false,
    onLoadMoreDiscover: () -> Unit = {},
    onDeclineOrCancelFriend: (String) -> Unit = onRemoveFriend,
    onInspectPlayer: (PlayerDirectoryEntry) -> Unit = {},
    onInspectFriend: (FriendEntry) -> Unit = {}
) {
    BackHandler { onBack() }
    var activeTab by remember { mutableStateOf(FriendsTab.ACCEPTED) }
    var query by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val acceptedFriends = remember(friends) { friends.filter { it.isAccepted } }
    val incomingRequests = remember(friends) { friends.filter { it.isIncomingPending } }
    val outgoingRequests = remember(friends) { friends.filter { it.isOutgoingPending } }
    val totalRequestCount = incomingRequests.size + outgoingRequests.size + pendingInvites.size
    val acceptedUids = remember(acceptedFriends) { acceptedFriends.map { it.friendUid }.toSet() }
    val pendingUids = remember(friends) { friends.filter { !it.isAccepted }.map { it.friendUid }.toSet() }

    LaunchedEffect(activeTab) {
        if (activeTab == FriendsTab.DISCOVER && searchResults.isEmpty()) {
            onSearch("")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.clip(CutCornerShape(6.dp)).background(PanelGlass).testTag("back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
                }
                Text("AMIGOS Y COMUNIDAD", style = MaterialTheme.typography.titleLarge, color = HoloGreen, fontWeight = FontWeight.Black)
            }
            // 3 Tabs: ACEPTADOS | DESCUBRIR | SOLICITUDES
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FriendsTab.entries.forEach { tab ->
                    val count = when (tab) {
                        FriendsTab.ACCEPTED -> acceptedFriends.size
                        FriendsTab.DISCOVER -> searchResults.size
                        FriendsTab.REQUESTS -> totalRequestCount
                    }
                    val active = tab == activeTab
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) AccentPurpleA855 else MatteSurfaceDark)
                            .border(
                                1.dp,
                                when {
                                    active -> AccentPurpleA855
                                    tab == FriendsTab.REQUESTS && totalRequestCount > 0 -> WarmGold
                                    else -> MatteBorderSubtle
                                },
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { activeTab = tab }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("friends_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${tab.label} ($count)",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = if (active) VoidBlack else TextPrimary
                        )
                    }
                }
            }
        }
        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(feedback!!, color = WarmGold, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(8.dp))

        Surface(
            color = PanelGlass,
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, NeonCyan.copy(alpha = 0.65f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
        ) {
            when (activeTab) {
                FriendsTab.ACCEPTED -> {
                    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = HoloGreen)
                                Text("AMIGOS ACEPTADOS (${acceptedFriends.size})", style = MaterialTheme.typography.labelLarge, color = HoloGreen)
                            }
                        }
                        if (acceptedFriends.isEmpty()) {
                            item {
                                Text(
                                    "Aún no tienes amigos aceptados. Usa la pestaña DESCUBRIR para encontrar jugadores de CYBERCLUB.",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            items(acceptedFriends, key = { it.friendUid.ifBlank { it.id } }) { f ->
                                val isPartner = duoPartner?.uid == f.friendUid
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(VoidBlack.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isPartner) HoloGreen.copy(alpha = 0.7f) else MatteBorderSubtle, RoundedCornerShape(8.dp))
                                        .clickable { onInspectFriend(f) }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(HoloGreen))
                                        Column {
                                            Text(f.displayName, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${f.playerCode} · ${if (isPartner) "En tu equipo Dúo" else "Toca para inspeccionar perfil 3D"}",
                                                color = if (isPartner) HoloGreen else TextSecondary,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onInspectFriend(f) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = NeonCyan),
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("friends_profile_${f.friendUid}")
                                        ) { Text("PERFIL", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                                        if (!isPartner) {
                                            Button(
                                                onClick = { onInviteFriendToDuo(f) { msg -> feedback = msg } },
                                                colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag("friends_invite_duo_${f.friendUid}")
                                            ) { Text("DÚO", fontSize = 9.sp, fontWeight = FontWeight.Black) }
                                        }
                                        IconButton(onClick = { onRemoveFriend(f.friendUid) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar amigo", tint = NeonMagenta)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FriendsTab.DISCOVER -> {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Buscar por nombre o ID público (CC-XXXX)") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                modifier = Modifier.weight(1f).testTag("discover_search_input")
                            )
                            Button(
                                onClick = { onSearch(query) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("discover_search_btn")
                            ) { Text("BUSCAR", fontWeight = FontWeight.Black) }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (searchResults.isEmpty() && !discoverLoading) {
                                item {
                                    Text(
                                        "No se encontraron jugadores visibles en el directorio. Pulsa BUSCAR (requiere Google Sign-In).",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            items(searchResults, key = { it.userId.ifBlank { it.id } }) { entry ->
                                val alreadyFriend = entry.userId in acceptedUids
                                val alreadyPending = entry.userId in pendingUids
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(VoidBlack.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                                        .clickable { onInspectPlayer(entry) }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(entry.displayName.ifBlank { "Jugador" }, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            BadgeRow(entry.badgeEnums, compact = true)
                                        }
                                        Text(
                                            "${entry.playerCode} · NV.${entry.effectiveLevel} · ${entry.rankTierEnum.label} · ${entry.wins}W / ${entry.kills}K",
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Button(
                                            onClick = { onInspectPlayer(entry) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = NeonCyan),
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("discover_profile_${entry.userId}")
                                        ) { Text("PERFIL", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                                        when {
                                            alreadyFriend -> Text("AMIGO", color = HoloGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 6.dp))
                                            alreadyPending -> Text("PENDIENTE", color = WarmGold, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                                            else -> Button(
                                                onClick = { onAddFriend(entry) { feedback = it } },
                                                colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag("discover_add_${entry.userId}")
                                            ) {
                                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("AÑADIR", fontSize = 9.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }
                            }
                            if (discoverHasMore) {
                                item {
                                    Button(
                                        onClick = onLoadMoreDiscover,
                                        enabled = !discoverLoading,
                                        colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = NeonCyan),
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("discover_load_more_btn")
                                    ) {
                                        Text(if (discoverLoading) "CARGANDO..." else "CARGAR MÁS JUGADORES", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                FriendsTab.REQUESTS -> {
                    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pendingInvites.isNotEmpty()) {
                            item {
                                Text("INVITACIONES A DÚO (${pendingInvites.size})", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                            }
                            items(pendingInvites, key = { it.id.ifBlank { it.fromUid } }) { inv ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(VoidBlack.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                                        .border(1.dp, WarmGold.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.fromName, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("${inv.mode} · ${inv.teamSize}", color = WarmGold, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = { onAcceptInvite(inv) { msg -> feedback = msg } },
                                            colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("ACEPTAR") }
                                        Button(
                                            onClick = { onDeclineInvite(inv) { msg -> feedback = msg } },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("NO") }
                                    }
                                }
                            }
                        }

                        item {
                            Text("SOLICITUDES RECIBIDAS (${incomingRequests.size})", style = MaterialTheme.typography.labelLarge, color = HoloGreen)
                        }
                        if (incomingRequests.isEmpty()) {
                            item { Text("No tienes solicitudes recibidas.", color = TextSecondary, style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(incomingRequests, key = { "in_${it.friendUid}" }) { f ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(VoidBlack.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                                        .border(1.dp, HoloGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.displayName, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text(f.playerCode, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onAcceptFriend(f.friendUid) },
                                            colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("ACEPTAR") }
                                        Button(
                                            onClick = { onDeclineOrCancelFriend(f.friendUid) },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("RECHAZAR") }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("SOLICITUDES ENVIADAS (${outgoingRequests.size})", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        }
                        if (outgoingRequests.isEmpty()) {
                            item { Text("No tienes solicitudes enviadas pendientes.", color = TextSecondary, style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(outgoingRequests, key = { "out_${it.friendUid}" }) { f ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(VoidBlack.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.displayName, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("${f.playerCode} · Esperando respuesta", color = WarmGold, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = { onDeclineOrCancelFriend(f.friendUid) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = NeonMagenta),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Text("CANCELAR") }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = WarmGold, modifier = Modifier.size(14.dp))
                                Text("MÓDULOS EXTERNOS PENDIENTES", style = MaterialTheme.typography.labelSmall, color = WarmGold)
                            }
                        }
                        items(GameCatalog.futureModules) { m ->
                            Text("• ${m.title}: ${m.description}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
