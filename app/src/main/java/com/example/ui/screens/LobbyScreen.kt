package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.zIndex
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppServerConfig
import com.example.data.model.BotDifficulty
import com.example.data.model.BrTeamSize
import com.example.data.model.CharacterId
import com.example.data.model.CharacterRosterSlot
import com.example.data.model.ChatMessage
import com.example.data.model.CyberRosterCatalog
import com.example.data.model.DuoPartner
import com.example.data.model.EvolutionCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.GameCatalog
import com.example.data.model.GameEvent
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.MapId
import com.example.data.model.MatchInvite
import com.example.data.model.UserProfile
import com.example.game.BundledCharacterSkinCatalog
import com.example.game.CharacterVariantStyles
import com.example.game.Cyber3DLobbyView
import com.example.game.Cyber3DPreviewController
import com.example.game.rememberCyber3DPreviewController
import com.example.ui.components.CharacterInspectOverlay
import com.example.ui.components.DuoSquadCard
import com.example.ui.components.IncomingDuoInviteBanner
import com.example.ui.components.InspectTab
import com.example.ui.components.LobbyBundledSkinChipBar
import com.example.ui.components.LobbyBundledSkinPickerDialog
import com.example.ui.components.LobbyCharacterPortraitPanel
import com.example.ui.components.LobbyFriendsDrawer
import com.example.ui.components.LobbyLeftHeroActions
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LobbyAccentIce
import com.example.ui.theme.LobbyAmberCta
import com.example.ui.theme.LobbyAmberCtaDeep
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
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import com.example.viewmodel.AppScreen
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp

private val SlantedCtaShape = GenericShape { size, _ ->
    val skew = size.height * 0.22f
    moveTo(skew, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - skew, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
fun LobbyScreen(
    profile: UserProfile?,
    selectedCharacterId: CharacterId,
    selectedWeaponId: String,
    selectedSkinId: String,
    selectedPetId: String,
    selectedMode: GameMode,
    selectedMap: MapId,
    selectedTeamSize: BrTeamSize,
    selectedBotDifficulty: BotDifficulty,
    quality: GraphicsQuality,
    shadowsEnabled: Boolean,
    events: List<GameEvent>,
    chatMessages: List<ChatMessage>,
    unreadMails: Int,
    canAccessAdminPanel: Boolean,
    canAccessOwnerPanel: Boolean,
    dailyReady: Boolean,
    isGuest: Boolean,
    appConfig: AppServerConfig,
    statusBanner: String?,
    onNavigate: (AppScreen) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (MapId) -> Unit,
    onSelectTeamSize: (BrTeamSize) -> Unit,
    onSelectBotDifficulty: (BotDifficulty) -> Unit,
    onClaimDaily: () -> Unit,
    onSendQuickChat: (String) -> Unit,
    onLinkGoogle: () -> Unit,
    onPlay: () -> Unit,
    onSignOut: () -> Unit,
    onUnlockPassPremium: ((String) -> Unit) -> Unit = {},
    onClaimPassReward: (level: Int, track: PassTrack, onDone: (String) -> Unit) -> Unit = { _, _, _ -> },
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onSaveRoyaleExclusions: ((bannerId: String, excludedIds: List<String>, onDone: (String?) -> Unit) -> Unit)? = null,
    onResetRoyaleBanner: ((bannerId: String, onDone: (String?) -> Unit) -> Unit)? = null,
    friends: List<FriendEntry> = emptyList(),
    pendingInvites: List<MatchInvite> = emptyList(),
    duoPartner: DuoPartner? = null,
    onInviteFriendToDuo: (FriendEntry, (String) -> Unit) -> Unit = { _, _ -> },
    onAcceptFriend: (String) -> Unit = {},
    onAcceptInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> },
    onDeclineInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> },
    onLeaveDuo: () -> Unit = {},
    equippedGliderId: String = "glider_cyber",
    onEquipCharacter: (CharacterId) -> Unit = {},
    onEquipSkin: (String) -> Unit = {},
    onInspectFriend: (FriendEntry) -> Unit = {},
    previewController: Cyber3DPreviewController = rememberCyber3DPreviewController()
) {
    LaunchedEffect(selectedCharacterId) {
        previewController.setPreviewMode("lobby", selectedCharacterId.id)
    }

    val character = remember(selectedCharacterId) { GameCatalog.character(selectedCharacterId) }
    val weapon = remember(selectedWeaponId) { GameCatalog.weapon(selectedWeaponId) }
    val skin = remember(selectedSkinId) { GameCatalog.skin(selectedSkinId) }
    val petDef = remember(selectedPetId) { EvolutionCatalog.pet(selectedPetId) }
    val rank = profile?.rankTierEnum
    val level = profile?.effectiveLevel ?: 1
    val xpProg = ((profile?.xp ?: 0L) % 300L) / 300f
    val inPreview = LocalInspectionMode.current

    // Rotación suave 360° SOLO en eje Y con inercia/damping + pinch zoom táctil
    var yawOffset by remember { mutableFloatStateOf(0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var heroZoom by remember { mutableFloatStateOf(1.08f) }
    var isDraggingCharacter by remember { mutableStateOf(false) }

    LaunchedEffect(isDraggingCharacter) {
        if (isDraggingCharacter) return@LaunchedEffect
        var lastNs = 0L
        while (abs(yawVelocity) > 0.008f) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 1f / 60f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                yawOffset += yawVelocity * dt
                yawVelocity *= exp(-6.5f * dt)
            }
        }
        yawVelocity = 0f
    }

    var chatComposerOpen by remember { mutableStateOf(false) }
    var quickChatInput by remember { mutableStateOf("") }
    var showBattlePassModal by remember { mutableStateOf(false) }
    var showLuckRoyaleModal by remember { mutableStateOf(false) }
    var showFriendsDrawer by remember { mutableStateOf(false) }
    var showRosterPanel by remember { mutableStateOf(false) }
    var showSkinPickerModal by remember { mutableStateOf(false) }
    var inspectSlot by remember { mutableStateOf<CharacterRosterSlot?>(null) }
    var inspectInitialTab by remember { mutableStateOf(InspectTab.INFO) }
    var duoFeedback by remember { mutableStateOf<String?>(null) }
    var passModalFeedback by remember { mutableStateOf<String?>(null) }
    val safePass = remember(profile) { resolveBattlePassState(profile) }
    val lobbyContext = androidx.compose.ui.platform.LocalContext.current
    val availableBundledSkins = remember(lobbyContext) {
        BundledCharacterSkinCatalog.loadAvailableFromAssets(lobbyContext)
    }
    var selectedBundledSkinFile by remember(lobbyContext, availableBundledSkins) {
        val saved = BundledCharacterSkinCatalog.getSavedPreviewFile(lobbyContext)
        mutableStateOf(saved?.takeIf { file -> availableBundledSkins.any { it.fileName == file } })
    }
    val rosterPrefs = remember(lobbyContext) {
        lobbyContext.getSharedPreferences("cyberclub_roster_prefs", android.content.Context.MODE_PRIVATE)
    }
    var equippedSlotId by remember {
        mutableStateOf(
            rosterPrefs.getString("selected_slot_id", null)
                ?: CyberRosterCatalog.availableGlbOnly.firstOrNull { it.skinId == selectedSkinId }?.slotId
                ?: CyberRosterCatalog.availableGlbOnly.first().slotId
        )
    }
    val activeRosterSlot = remember(equippedSlotId, selectedCharacterId, selectedSkinId) {
        CyberRosterCatalog.allTwenty.firstOrNull { it.slotId == equippedSlotId }
            ?: CyberRosterCatalog.availableGlbOnly.firstOrNull { it.skinId == selectedSkinId }
            ?: CyberRosterCatalog.availableGlbOnly.firstOrNull { it.characterId == selectedCharacterId }
            ?: CyberRosterCatalog.availableGlbOnly.first()
    }
    val activeVisualStyle = remember(activeRosterSlot.slotId) {
        CharacterVariantStyles.forSlot(activeRosterSlot.slotId)
    }
    BackHandler(enabled = showSkinPickerModal) {
        showSkinPickerModal = false
    }

    val avatarBitmap = remember(profile?.avatarBase64) {
        val raw = profile?.avatarBase64 ?: return@remember null
        runCatching {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    val mapDrawable = remember(selectedMap) { R.drawable.img_map_forest_v4_1798164195637 }
    val latestChat = chatMessages.lastOrNull()
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val playInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "play_press_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // 1. Estación futurista + personaje 3D centrado en y=0, cámara bloqueada, giro Y-only 360°
        if (inPreview) {
            Image(
                painter = painterResource(id = R.drawable.img_lobby_station_bg_1798743668793),
                contentDescription = "Fondo estación futurista",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Cyber3DLobbyView(
                character = character,
                skin = skin,
                weapon = weapon,
                pet = petDef,
                yawOffset = yawOffset,
                quality = quality,
                shadowsEnabled = true,
                rainEnabled = false,
                hidePedestalFloor = false,
                showCircularPlatform = true,
                zoom = heroZoom,
                visualStyle = activeVisualStyle,
                overrideBundledGlbFileName = selectedBundledSkinFile,
                lobbyBgResId = R.drawable.img_lobby_station_bg_1798743668793,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            isDraggingCharacter = true
                            val delta = pan.x * 0.011f
                            yawOffset += delta
                            yawVelocity = (delta * 38f).coerceIn(-12f, 12f)
                            if (gestureZoom != 1f) {
                                heroZoom = (heroZoom * gestureZoom).coerceIn(0.8f, 1.75f)
                            }
                            isDraggingCharacter = false
                        }
                    }
            )
        }

        // Viñeteado suave en tono acero oscuro (#0F171E) en bordes superior/inferior sin apagar el centro
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to LobbyDarkBase.copy(alpha = 0.50f),
                        0.18f to Color.Transparent,
                        0.80f to Color.Transparent,
                        1.0f to LobbyDarkBase.copy(alpha = 0.72f)
                    )
                )
        )

        // Safe-area horizontal
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 6.dp, bottom = 4.dp, end = 8.dp)
        ) {
            // === IZQUIERDA COMPACTA: Perfil + Pase + Menú lateral + Vestuario/Habilidades/Inspección + Skins ===
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxHeight()
                    .width(152.dp)
                    .padding(start = 8.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(LobbyPanelDark)
                        .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
                        .clickable { onNavigate(AppScreen.PROFILE) }
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                        .testTag("lobby_profile_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(LobbyPanelSteel)
                            .border(0.8.dp, LobbyBorderAccent, RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                avatarBitmap.asImageBitmap(),
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            profile?.displayName ?: "CyberPilot",
                            fontFamily = RajdhaniFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "NV.$level · ${(rank?.label ?: "Bronce").uppercase()}",
                            fontFamily = InterFamily,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = LobbyAccentIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { xpProg },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp)),
                            color = LobbyAmberCta,
                            trackColor = LobbyDarkBase
                        )
                    }
                }

                // Botón PASE DE BATALLA -> abre SIEMPRE modal superpuesto con estado seguro
                FreeFireSideTab(
                    label = "PASE · NV.${safePass.level}",
                    icon = Icons.Default.WorkspacePremium,
                    active = true,
                    testTag = "lobby_btn_pass",
                    onClick = { showBattlePassModal = true }
                )

                // Menú lateral compacto con scroll
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    FreeFireSideTab("PERSONAJES", Icons.Default.Person, false, "lobby_btn_characters") {
                        onNavigate(AppScreen.CHARACTERS)
                    }
                    FreeFireSideTab("ARMAS", Icons.Default.Shield, false, "lobby_btn_armory") {
                        onNavigate(AppScreen.ARMORY)
                    }
                    FreeFireSideTab("INVENTARIO", Icons.Default.Inventory2, false, "lobby_btn_inventory") {
                        onNavigate(AppScreen.INVENTORY)
                    }
                    FreeFireSideTab("AMIGOS", Icons.Default.Groups, false, "lobby_btn_friends_side") {
                        onNavigate(AppScreen.FRIENDS)
                    }
                    FreeFireSideTab("PERFIL", Icons.Default.CheckCircle, false, "lobby_btn_profile_side") {
                        onNavigate(AppScreen.PROFILE)
                    }
                    FreeFireSideTab("ESTADÍSTICAS", Icons.Default.Leaderboard, false, "lobby_btn_stats") {
                        onNavigate(AppScreen.RANKING)
                    }
                    FreeFireSideTab("TIENDA", Icons.Default.ShoppingBag, false, "lobby_btn_shop") {
                        onNavigate(AppScreen.SHOP)
                    }
                    FreeFireSideTab("EVENTOS", Icons.Default.Event, false, "lobby_btn_events") {
                        onNavigate(AppScreen.EVENTS)
                    }
                    FreeFireSideTab("MISIONES", Icons.Default.TaskAlt, false, "lobby_btn_missions") {
                        onNavigate(AppScreen.EVENTS)
                    }
                }

                // Acciones del personaje reubicadas debajo del menú lateral (deja el centro libre)
                LobbyLeftHeroActions(
                    zoom = heroZoom,
                    onZoomIn = { heroZoom = (heroZoom + 0.15f).coerceIn(0.8f, 1.75f) },
                    onZoomOut = { heroZoom = (heroZoom - 0.15f).coerceIn(0.8f, 1.75f) },
                    onWardrobe = { onNavigate(AppScreen.CHARACTERS) },
                    onAbilities = {
                        inspectInitialTab = InspectTab.ABILITIES
                        inspectSlot = activeRosterSlot
                    },
                    onInspect = {
                        inspectInitialTab = InspectTab.INFO
                        inspectSlot = activeRosterSlot
                    }
                )

                // Selector compacto de skins GLB (13 modelos en assets/models/characters/)
                LobbyBundledSkinChipBar(
                    skins = availableBundledSkins,
                    selectedFileName = selectedBundledSkinFile,
                    fallbackLabel = activeRosterSlot.displayName,
                    onSelectFile = { fileName ->
                        selectedBundledSkinFile = fileName
                        BundledCharacterSkinCatalog.savePreviewFile(lobbyContext, fileName)
                        yawOffset = 0f
                    },
                    onOpenPicker = { showSkinPickerModal = true }
                )
            }

            // === ARRIBA DERECHA: Cápsulas compactas (monedas/diamantes con +) + amigos, correo, ajustes ===
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurrencyCapsule(
                        icon = Icons.Default.MonetizationOn,
                        iconTint = WarmGold,
                        amount = numberFmt.format(profile?.coins ?: 0L),
                        contentDesc = "Monedas",
                        onAddClick = { onNavigate(AppScreen.SHOP) }
                    )
                    CurrencyCapsule(
                        icon = Icons.Default.Diamond,
                        iconTint = NeonCyan,
                        amount = numberFmt.format(profile?.diamonds ?: 0L),
                        contentDesc = "Diamantes",
                        onAddClick = { onNavigate(AppScreen.SHOP) }
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(LobbyPanelDark)
                            .border(1.dp, LobbyBorderThin, RoundedCornerShape(4.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            IconButton(onClick = { showFriendsDrawer = true }, modifier = Modifier.testTag("lobby_friends_btn")) {
                                Icon(Icons.Default.Groups, contentDescription = "Amigos", tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                            if (pendingInvites.isNotEmpty() || friends.any { it.status == "PENDING" }) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 9.dp, end = 9.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(LobbyAmberCta)
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { onNavigate(AppScreen.MAIL) }, modifier = Modifier.testTag("lobby_mail_btn")) {
                                Icon(Icons.Default.Mail, contentDescription = "Correo", tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                            if (unreadMails > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(LobbyAccentIce)
                                )
                            }
                        }
                        IconButton(onClick = { onNavigate(AppScreen.SETTINGS) }, modifier = Modifier.testTag("lobby_settings_btn")) {
                            Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Acciones secundarias compactas y discretas
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(LobbyPanelDark)
                            .border(0.8.dp, LobbyBorderAccent, RoundedCornerShape(3.dp))
                            .clickable { showLuckRoyaleModal = true }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("lobby_btn_luck_royale"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = "Luck Royale", tint = LobbyAccentIce, modifier = Modifier.size(11.dp))
                        Text(
                            "ROYALE",
                            fontFamily = RajdhaniFamily,
                            fontSize = 8.5.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(LobbyPanelDark)
                            .border(0.8.dp, if (dailyReady) LobbyAmberCta else LobbyBorderThin, RoundedCornerShape(3.dp))
                            .clickable(onClick = onClaimDaily)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("lobby_btn_daily"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = "Racha Diaria", tint = if (dailyReady) LobbyAmberCta else TextSecondary, modifier = Modifier.size(11.dp))
                        Text(
                            if (dailyReady) "DIARIO" else "D${profile?.loginStreak ?: 1}",
                            fontFamily = RajdhaniFamily,
                            fontSize = 8.5.sp,
                            color = if (dailyReady) LobbyAmberCta else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                    }
                    if (canAccessAdminPanel) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(LobbyPanelSteel)
                                .border(1.dp, LobbyBorderAccent, RoundedCornerShape(3.dp))
                                .clickable { onNavigate(AppScreen.ADMIN_PANEL) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("lobby_btn_owner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Panel Admin", tint = TextPrimary, modifier = Modifier.size(12.dp))
                            Text(
                                if (canAccessOwnerPanel) "OWNER" else "ADMIN",
                                fontFamily = RajdhaniFamily,
                                fontSize = 9.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    val showLinkGoogle = false
                    if (isGuest && showLinkGoogle) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(LobbyPanelSteel)
                                .border(1.dp, LobbyBorderAccent, RoundedCornerShape(3.dp))
                                .clickable(onClick = onLinkGoogle)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("lobby_link_google_btn")
                        ) {
                            Text("VINCULAR GOOGLE", fontFamily = RajdhaniFamily, fontSize = 9.sp, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(LobbyPanelDark)
                            .border(1.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
                            .clickable(onClick = onSignOut)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("lobby_signout_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Salir", tint = TextSecondary, modifier = Modifier.size(12.dp))
                        Text(
                            if (isGuest) "ACCEDER" else "SALIR",
                            fontFamily = RajdhaniFamily,
                            fontSize = 9.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }

                if (statusBanner != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(LobbyPanelSteelSolid)
                            .border(1.dp, LobbyBorderAccent, RoundedCornerShape(3.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(statusBanner, fontFamily = InterFamily, fontSize = 9.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // === DERECHA CENTRO: Panel retráctil de retratos de los 20 personajes organizados por rareza ===
            LobbyCharacterPortraitPanel(
                equippedSkinId = selectedSkinId,
                equippedSlotId = activeRosterSlot.slotId,
                expanded = showRosterPanel,
                onToggleExpanded = { showRosterPanel = !showRosterPanel },
                onSelectSlot = { slot ->
                    selectedBundledSkinFile = null
                    BundledCharacterSkinCatalog.savePreviewFile(lobbyContext, null)
                    equippedSlotId = slot.slotId
                    rosterPrefs.edit().putString("selected_slot_id", slot.slotId).apply()
                    onEquipCharacter(slot.characterId)
                    onEquipSkin(slot.skinId)
                    duoFeedback = if (slot.glbAvailable) {
                        "${slot.displayName} equipado (GLB original)."
                    } else {
                        "${slot.displayName} equipado (variante sobre ${slot.baseGlbFileName})."
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 86.dp)
            )

            // === ABAJO CENTRO: Solo barra discreta de chat y navegación secundaria limpia (personaje totalmente despejado) ===
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 158.dp, end = 180.dp, bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(LobbyPanelDark)
                        .border(1.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Chat,
                        contentDescription = "Chat",
                        tint = LobbyAccentIce,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable { onNavigate(AppScreen.SOCIAL_CLANS) }
                    )
                    if (chatComposerOpen) {
                        BasicTextField(
                            value = quickChatInput,
                            onValueChange = { quickChatInput = it.take(80) },
                            singleLine = true,
                            cursorBrush = SolidColor(LobbyAmberCta),
                            textStyle = TextStyle(fontFamily = InterFamily, color = TextPrimary, fontSize = 9.5.sp),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (quickChatInput.isEmpty()) {
                                    Text("Escribir en chat...", fontFamily = InterFamily, fontSize = 9.sp, color = TextSecondary, maxLines = 1)
                                }
                                inner()
                            }
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    val clean = quickChatInput.trim()
                                    if (clean.isNotEmpty()) {
                                        onSendQuickChat(clean)
                                        quickChatInput = ""
                                    }
                                    chatComposerOpen = false
                                }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = LobbyAmberCta, modifier = Modifier.size(13.dp))
                        }
                    } else {
                        Text(
                            text = when {
                                latestChat != null -> "${latestChat.senderName}: ${latestChat.text}"
                                isGuest -> "Chat local · Toca para Chat"
                                else -> "Chat global · Toca para escribir"
                            },
                            fontFamily = InterFamily,
                            fontSize = 9.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (isGuest) onNavigate(AppScreen.SOCIAL_CLANS) else chatComposerOpen = true
                                }
                        )
                    }
                }

                // Barra inferior limpia con separadores finos
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(3.dp))
                        .background(LobbyPanelDark)
                        .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineDockAction("ARMAS", Icons.Default.Shield, "lobby_dock_armory") {
                        onNavigate(AppScreen.ARMORY)
                    }
                    DockDivider()
                    InlineDockAction("MASCOTAS", Icons.Default.Pets, "lobby_dock_pets") {
                        onNavigate(AppScreen.INVENTORY)
                    }
                    DockDivider()
                    InlineDockAction("COLECCIÓN", Icons.Default.Checkroom, "lobby_dock_collection") {
                        onNavigate(AppScreen.CHARACTERS)
                    }
                    DockDivider()
                    InlineDockAction("CLAN", Icons.Default.Groups, "lobby_dock_clan") {
                        onNavigate(AppScreen.SOCIAL_CLANS)
                    }
                    DockDivider()
                    InlineDockAction("SALAS", Icons.Default.MeetingRoom, "lobby_dock_rooms") {
                        onNavigate(AppScreen.PRIVATE_ROOM)
                    }
                    DockDivider()
                    InlineDockAction("TORNEOS", Icons.Default.EmojiEvents, "lobby_dock_tournaments") {
                        onNavigate(AppScreen.TOURNAMENT)
                    }
                    DockDivider()
                    InlineDockAction("CLASIF.", Icons.Default.Leaderboard, "lobby_ranking_btn") {
                        onNavigate(AppScreen.RANKING)
                    }
                }
            }

            // === ABAJO DERECHA: Tarjeta Equipo compacta + Modo/Mapa compacto + botón ámbar JUGAR (#F2B705) ===
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(172.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DuoSquadCard(
                    myName = profile?.displayName ?: "TÚ",
                    partner = duoPartner,
                    pendingInviteCount = pendingInvites.size,
                    onOpenFriendsDrawer = { showFriendsDrawer = true },
                    onLeaveDuo = onLeaveDuo
                )

                // Caja rectangular compacta de Modo + miniatura de Mapa + flechas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(LobbyPanelDark)
                        .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Izquierda: modo y equipo/bots con flechas
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clickable {
                                        val list = GameMode.entries
                                        onSelectMode(list[(list.indexOf(selectedMode) - 1 + list.size) % list.size])
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Modo anterior", tint = LobbyAccentIce, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                selectedMode.shortLabel,
                                fontFamily = RajdhaniFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clickable {
                                        val list = GameMode.entries
                                        onSelectMode(list[(list.indexOf(selectedMode) + 1) % list.size])
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Siguiente modo", tint = LobbyAccentIce, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Sub-etiqueta equipo/dificultad clicable para ciclar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (selectedMode.isBattleRoyale) {
                                        val list = BrTeamSize.entries
                                        onSelectTeamSize(list[(list.indexOf(selectedTeamSize) + 1) % list.size])
                                    } else {
                                        val list = BotDifficulty.entries
                                        onSelectBotDifficulty(list[(list.indexOf(selectedBotDifficulty) + 1) % list.size])
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (selectedMode.isBattleRoyale) selectedTeamSize.label else "IA · ${selectedBotDifficulty.label.uppercase()}",
                                fontFamily = InterFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                color = LobbyAccentIce,
                                maxLines = 1
                            )
                        }
                    }

                    // Derecha: miniatura del mapa clicable para cambiar
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .fillMaxHeight()
                            .border(width = 0.5.dp, color = LobbyBorderThin)
                            .clickable {
                                val nextIdx = (MapId.entries.indexOf(selectedMap) + 1) % MapId.entries.size
                                onSelectMap(MapId.entries[nextIdx])
                            }
                            .testTag("lobby_map_card")
                    ) {
                        val previewPainter = if (inPreview) painterResource(id = mapDrawable) else null
                        AsyncImage(
                            model = mapDrawable,
                            contentDescription = selectedMap.label,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.35f to Color.Transparent,
                                        1.0f to LobbyDarkBase.copy(alpha = 0.90f)
                                    )
                                )
                        )
                        Text(
                            selectedMap.label.uppercase(),
                            fontFamily = RajdhaniFamily,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        )
                    }
                }

                // Botón principal JUGAR en ámbar (#F2B705) compacto con tipografía Rajdhani
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .clip(SlantedCtaShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(LobbyAmberCta, LobbyAmberCtaDeep)
                            )
                        )
                        .border(1.dp, Color(0x99FFF1B8), SlantedCtaShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = onPlay
                        )
                        .testTag("lobby_play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "JUGAR",
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        letterSpacing = 2.2.sp,
                        color = LobbyDarkBase,
                        maxLines = 1
                    )
                }
            }
        }

        if (showBattlePassModal) {
            CyberBattlePassModal(
                state = safePass,
                feedbackMessage = passModalFeedback,
                onUpgradePremium = {
                    onUnlockPassPremium { msg -> passModalFeedback = msg }
                },
                onClaimReward = { lvl, track ->
                    onClaimPassReward(lvl, track) { msg -> passModalFeedback = msg }
                },
                onDismiss = {
                    showBattlePassModal = false
                    passModalFeedback = null
                }
            )
        }

        if (showLuckRoyaleModal) {
            LuckRoyaleOverlayModal(
                diamondsBalance = profile?.diamonds ?: 0L,
                ownedIds = RoyaleRewardCatalog.ownedPrizeIds(profile),
                savedWonIds = profile?.royaleWonIds?.toSet().orEmpty(),
                savedExcludedByBanner = profile?.royaleExcludedByBanner.orEmpty(),
                onSpinRoyale = onSpinRoyale,
                onSaveExclusions = onSaveRoyaleExclusions,
                onResetBanner = onResetRoyaleBanner,
                onDismiss = { showLuckRoyaleModal = false }
            )
        }

        // Live incoming Duo invite banner
        val firstInvite = pendingInvites.firstOrNull()
        if (firstInvite != null && !showFriendsDrawer) {
            IncomingDuoInviteBanner(
                invite = firstInvite,
                onAccept = {
                    onAcceptInvite(firstInvite) { msg -> duoFeedback = msg }
                },
                onDecline = {
                    onDeclineInvite(firstInvite) { msg -> duoFeedback = msg }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 8.dp)
            )
        }

        // Quick Friends & Duo Invite Drawer right inside the Lobby
        if (showFriendsDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.45f))
                    .clickable { showFriendsDrawer = false }
            ) {
                LobbyFriendsDrawer(
                    friends = friends,
                    invites = pendingInvites,
                    partner = duoPartner,
                    isGuest = isGuest,
                    feedback = duoFeedback,
                    onInviteDuo = { fr ->
                        onInviteFriendToDuo(fr) { msg -> duoFeedback = msg }
                    },
                    onAcceptFriend = onAcceptFriend,
                    onAcceptInvite = { inv ->
                        onAcceptInvite(inv) { msg -> duoFeedback = msg }
                    },
                    onDeclineInvite = { inv ->
                        onDeclineInvite(inv) { msg -> duoFeedback = msg }
                    },
                    onLeaveDuo = onLeaveDuo,
                    onInspectFriend = { fr ->
                        showFriendsDrawer = false
                        onInspectFriend(fr)
                    },
                    onOpenFullFriends = {
                        showFriendsDrawer = false
                        onNavigate(AppScreen.FRIENDS)
                    },
                    onLinkGoogle = {
                        showFriendsDrawer = false
                        onLinkGoogle()
                    },
                    onDismiss = { showFriendsDrawer = false },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .clickable(enabled = false) {}
                )
            }
        }

        // Full 360° pinch-zoom character inspection overlay (Vestuario / Habilidades / Inspección)
        val currentInspectSlot = inspectSlot
        if (currentInspectSlot != null) {
            CharacterInspectOverlay(
                slot = currentInspectSlot,
                equippedWeaponId = selectedWeaponId,
                equippedPetId = selectedPetId,
                equippedGliderId = equippedGliderId,
                quality = quality,
                initialTab = inspectInitialTab,
                isCurrentlyEquipped = currentInspectSlot.slotId == activeRosterSlot.slotId,
                onEquipSlot = {
                    selectedBundledSkinFile = null
                    BundledCharacterSkinCatalog.savePreviewFile(lobbyContext, null)
                    equippedSlotId = currentInspectSlot.slotId
                    rosterPrefs.edit().putString("selected_slot_id", currentInspectSlot.slotId).apply()
                    onEquipCharacter(currentInspectSlot.characterId)
                    onEquipSkin(currentInspectSlot.skinId)
                    duoFeedback = if (currentInspectSlot.glbAvailable) {
                        "${currentInspectSlot.displayName} equipado."
                    } else {
                        "${currentInspectSlot.displayName} equipado (base ${currentInspectSlot.baseGlbFileName})."
                    }
                    inspectSlot = null
                },
                onOpenWardrobe = { onNavigate(AppScreen.CHARACTERS) },
                onDismiss = { inspectSlot = null }
            )
        }

        // Modal selector de las 13 skins GLB disponibles en assets/models/characters/
        if (showSkinPickerModal) {
            LobbyBundledSkinPickerDialog(
                skins = availableBundledSkins,
                selectedFileName = selectedBundledSkinFile,
                onSelectFile = { fileName ->
                    selectedBundledSkinFile = fileName
                    BundledCharacterSkinCatalog.savePreviewFile(lobbyContext, fileName)
                    yawOffset = 0f
                    showSkinPickerModal = false
                },
                onResetToEquipped = {
                    selectedBundledSkinFile = null
                    BundledCharacterSkinCatalog.savePreviewFile(lobbyContext, null)
                    yawOffset = 0f
                    showSkinPickerModal = false
                },
                onDismiss = { showSkinPickerModal = false },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun FreeFireSideTab(
    label: String,
    icon: ImageVector,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlighted = active || pressed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(27.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (highlighted) LobbyPanelSteelSolid else LobbyPanelDark)
            .border(width = 0.7.dp, color = if (highlighted) LobbyBorderAccent else LobbyBorderThin, shape = RoundedCornerShape(2.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = LobbyAccentIce),
                onClick = onClick
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Barra vertical fina en azul hielo / ámbar para el ítem activo
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight()
                .background(
                    when {
                        active -> LobbyAmberCta
                        pressed -> LobbyAccentIce
                        else -> Color.Transparent
                    }
                )
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            icon,
            contentDescription = label,
            tint = if (highlighted) TextPrimary else TextSecondary,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            fontFamily = RajdhaniFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = if (highlighted) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CurrencyCapsule(
    icon: ImageVector,
    iconTint: Color,
    amount: String,
    contentDesc: String,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(LobbyPanelDark)
            .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(3.dp))
            .height(25.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(5.dp))
        Icon(icon, contentDescription = contentDesc, tint = iconTint, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            amount,
            fontFamily = InterFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1
        )
        Spacer(Modifier.width(5.dp))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(21.dp)
                .background(LobbyPanelSteel)
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Recargar $contentDesc", tint = LobbyAccentIce, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable
private fun InlineDockAction(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = LobbyAccentIce, modifier = Modifier.size(11.dp))
        Text(
            label,
            fontFamily = RajdhaniFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(14.dp)
            .background(LobbyBorderThin)
    )
}

