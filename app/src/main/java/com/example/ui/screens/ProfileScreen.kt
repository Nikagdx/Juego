package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AchievementCategory
import com.example.data.model.AchievementDef
import com.example.data.model.AppServerConfig
import com.example.data.model.CharacterId
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.MatchHistoryRecord
import com.example.data.model.MatchReplayRecord
import com.example.data.model.PlayerRole
import com.example.data.model.RankTier
import com.example.data.model.UserProfile
import com.example.game.Cyber3DLobbyView
import com.example.ui.components.BadgeRow
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min

private enum class ProfileTab(val label: String, val icon: ImageVector) {
    RESUMEN("RESUMEN", Icons.Default.Person),
    RANGO("RANGO", Icons.Default.Shield),
    HISTORIAL("HISTORIAL", Icons.Default.History),
    INSIGNIAS("INSIGNIAS", Icons.Default.EmojiEvents),
    CUENTA("CUENTA", Icons.Default.ManageAccounts)
}

private data class SafeProfileViewData(
    val uid: String = "CC-000000",
    val uidLabel: String = "UID pendiente",
    val nickname: String = "Invitado",
    val level: Int = 1,
    val likes: Int = 0,
    val seasonRank: String = "Bronce I",
    val seasonPoints: Long = 0L,
    val badges: List<String> = emptyList(),
    val equippedPet: String? = null,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val kills: Long = 0L,
    val winRatePct: Int = 0,
    val kdrFormatted: String = "0.00"
)

private fun resolveSafeProfileData(profile: UserProfile?, selectedPetId: String?): SafeProfileViewData {
    val fallback = SafeProfileViewData(equippedPet = selectedPetId?.takeIf { it.isNotBlank() })
    if (profile == null) return fallback
    return runCatching {
        val rawCode = profile.playerCode.trim()
        val hasUid = rawCode.isNotBlank() && rawCode != "CC-000000"
        val cleanName = profile.displayName.trim().ifBlank { "Invitado" }
        val safeLevel = profile.effectiveLevel.coerceAtLeast(1)
        val safePoints = profile.rankPoints.coerceAtLeast(0L)
        val safeRank = profile.rankTierEnum.label.ifBlank { "Bronce I" }
        val safeLikes = 0
        SafeProfileViewData(
            uid = if (rawCode.isNotBlank()) rawCode else "CC-000000",
            uidLabel = if (hasUid) rawCode else "UID pendiente",
            nickname = cleanName,
            level = safeLevel,
            likes = safeLikes,
            seasonRank = safeRank,
            seasonPoints = safePoints,
            badges = profile.badges.filter { it.isNotBlank() },
            equippedPet = selectedPetId?.takeIf { it.isNotBlank() },
            wins = profile.wins.coerceAtLeast(0L),
            matchesPlayed = profile.matchesPlayed.coerceAtLeast(0L),
            kills = profile.kills.coerceAtLeast(0L),
            winRatePct = profile.winRatePct.coerceIn(0, 100),
            kdrFormatted = profile.kdrFormatted.ifBlank { "0.00" }
        )
    }.getOrElse { fallback }
}

private fun copyUidToClipboard(context: Context, uid: String): Boolean = runCatching {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return false
    clipboard.setPrimaryClip(ClipData.newPlainText("CyberClub UID", uid))
    true
}.getOrDefault(false)

private fun shareProfileCard(context: Context, data: SafeProfileViewData) {
    runCatching {
        val text = "CyberClub · ${data.nickname} (Nv.${data.level})\n" +
            "UID: ${data.uidLabel}\n" +
            "Rango: ${data.seasonRank} (${data.seasonPoints} RP)\n" +
            "Victorias: ${data.wins} · Bajas: ${data.kills} · KDR: ${data.kdrFormatted}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Compartir perfil CyberClub"))
    }
}

fun decodeAvatarBase64(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

private fun encodeCroppedAvatar(src: Bitmap, zoom: Float, panX: Float, panY: Float): String {
    val size = 256
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val minDim = min(src.width, src.height).toFloat()
    val baseScale = size / minDim
    val finalScale = baseScale * zoom.coerceIn(1f, 3f)
    val drawW = src.width * finalScale
    val drawH = src.height * finalScale
    val left = (size - drawW) / 2f + panX * (size * 0.4f)
    val top = (size - drawH) / 2f + panY * (size * 0.4f)
    val dst = android.graphics.RectF(left, top, left + drawW, top + drawH)
    canvas.drawBitmap(src, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))

    val baos = ByteArrayOutputStream()
    out.compress(Bitmap.CompressFormat.JPEG, 78, baos)
    out.recycle()
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
}

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    history: List<MatchHistoryRecord>,
    localReplays: List<MatchReplayRecord> = emptyList(),
    appConfig: AppServerConfig,
    selectedCharacterId: CharacterId,
    selectedWeaponId: String,
    selectedSkinId: String,
    selectedPetId: String,
    selectedTitleId: String,
    selectedFrameId: String,
    showcaseSkins: List<String>,
    isGuest: Boolean,
    onEquipPet: (String) -> Unit,
    onEquipTitle: (String) -> Unit,
    onEquipFrame: (String) -> Unit,
    onToggleShowcase: (String) -> Unit,
    onClaimAchievement: (AchievementDef, (String) -> Unit) -> Unit,
    onRename: (String, (String) -> Unit) -> Unit,
    onUpdateAvatar: (String?, (String) -> Unit) -> Unit,
    onLinkGoogle: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current

    val safeProfile = remember(profile) { profile ?: UserProfile(displayName = "Invitado", level = 1L, rankPoints = 0L) }
    val safeData = remember(profile, selectedPetId) { resolveSafeProfileData(profile, selectedPetId) }

    var activeTab by remember { mutableStateOf(ProfileTab.RESUMEN) }
    var achCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var selectedReplayId by remember(localReplays) { mutableStateOf(localReplays.firstOrNull()?.id) }
    var replayStepIdx by remember(selectedReplayId) { mutableStateOf(0) }

    // Smooth Y-only 360° drag spin with inertia/damping (does not alter GLB loader or camera)
    var yawOffset by remember { mutableFloatStateOf(0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var isDraggingModel by remember { mutableStateOf(false) }

    LaunchedEffect(isDraggingModel) {
        if (isDraggingModel) return@LaunchedEffect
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

    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Photo Picker crop modal state
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropZoom by remember { mutableFloatStateOf(1f) }
    var cropPanX by remember { mutableFloatStateOf(0f) }
    var cropPanY by remember { mutableFloatStateOf(0f) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        pendingBitmap = bmp
                        cropZoom = 1f
                        cropPanX = 0f
                        cropPanY = 0f
                    }
                }
            }.onFailure {
                feedback = "No se pudo leer la imagen seleccionada."
            }
        }
    }

    val currentAvatar = remember(profile?.avatarBase64) { decodeAvatarBase64(profile?.avatarBase64) }
    val character = remember(selectedCharacterId) { GameCatalog.character(selectedCharacterId) }
    val weapon = remember(selectedWeaponId) { GameCatalog.weapon(selectedWeaponId) }
    val skin = remember(selectedSkinId) { GameCatalog.skin(selectedSkinId) }
    val petDef = remember(selectedPetId) { EvolutionCatalog.pet(selectedPetId) }
    val frameDef = remember(selectedFrameId) { EvolutionCatalog.frame(selectedFrameId) }
    val titleDef = remember(selectedTitleId) { EvolutionCatalog.title(selectedTitleId) }

    val renameCostLabel = if (safeProfile.roleEnum == PlayerRole.OWNER) {
        "GRATIS (OWNER)"
    } else if (isGuest) {
        "Gratis (local)"
    } else {
        "${appConfig.renameCostCoins} Monedas" + if (appConfig.renameCostDiamonds > 0L) " · ${appConfig.renameCostDiamonds} Gemas" else ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Subtle sober matte radial background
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
            // === CABECERA SOBRIA ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "PERFIL",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "· ${safeData.nickname}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!feedback.isNullOrBlank()) {
                        Text(
                            text = feedback!!,
                            color = HoloGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(MatteSurfaceDark)
                                .border(1.dp, HoloGreen.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    val showLinkGoogle = false
                    if (isGuest && showLinkGoogle) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(CtaYellowClean)
                                .clickable(onClick = onLinkGoogle)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("profile_link_google_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "VINCULAR GOOGLE",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = VoidBlack,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // === 3 ZONAS PRINCIPALES (Izquierda: pestañas | Centro: 3D | Derecha: ficha) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // --- ZONA IZQUIERDA: columna compacta de pestañas ---
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProfileTab.entries.forEach { tab ->
                        val active = tab == activeTab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MatteSurfaceSolid else MatteSurfaceDark)
                                .border(
                                    1.dp,
                                    if (active) AccentPurpleA855 else MatteBorderSubtle,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { activeTab = tab }
                                .testTag("profile_tab_${tab.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(if (active) AccentPurpleA855 else Color.Transparent)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) TextPrimary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = tab.label,
                                fontSize = 9.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // --- ZONA CENTRO: personaje 3D sobre tarima oscura + mascota + acciones compactas ---
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                ) {
                    if (inPreview) {
                        Image(
                            painter = painterResource(id = R.drawable.img_lobby_hangar_bg_1798533159597),
                            contentDescription = "Vista previa personaje",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Cyber3DLobbyView(
                            character = character,
                            skin = skin,
                            weapon = weapon,
                            pet = petDef,
                            lobbyBgResId = R.drawable.img_lobby_hangar_bg_1798533159597,
                            yawOffset = yawOffset,
                            rainEnabled = false,
                            showCircularPlatform = true,
                            zoom = 1.12f,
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
                                            yawOffset += delta
                                            yawVelocity = (delta * 52f).coerceIn(-12f, 12f)
                                        }
                                    )
                                }
                        )
                    }

                    // Etiqueta superior discreta de mascota / agente
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp, start = 8.dp, end = 8.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MatteSurfaceDark.copy(alpha = 0.85f))
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Pets,
                            contentDescription = null,
                            tint = AccentPurpleA855,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (safeData.equippedPet != null) {
                                "${character.name} · ${petDef.name}"
                            } else {
                                "${character.name} · Sin mascota"
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Botones compactos de acción: foto, copiar UID, compartir
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to VoidBlack.copy(alpha = 0.86f)
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactProfileAction(
                            label = "FOTO",
                            icon = Icons.Default.PhotoCamera,
                            testTag = "change_avatar_button",
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        CompactProfileAction(
                            label = "COPIAR UID",
                            icon = Icons.Default.ContentCopy,
                            testTag = "profile_copy_uid_center_btn",
                            onClick = {
                                val copied = copyUidToClipboard(context, safeData.uid)
                                feedback = if (copied) "UID copiado: ${safeData.uid}" else "No se pudo copiar el UID."
                            }
                        )
                        CompactProfileAction(
                            label = "COMPARTIR",
                            icon = Icons.Default.Share,
                            testTag = "profile_share_btn",
                            onClick = { shareProfileCard(context, safeData) }
                        )
                    }
                }

                // --- ZONA DERECHA: panel de ficha y pestañas ---
                Column(
                    modifier = Modifier
                        .weight(1.38f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        ProfileTab.RESUMEN -> {
                            // Ficha principal: marco/avatar, nombre, nivel, likes, UID con copiar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(VoidBlack)
                                        .border(2.dp, Color(frameDef.primaryHex).copy(alpha = 0.85f), CircleShape)
                                ) {
                                    if (currentAvatar != null) {
                                        Image(
                                            bitmap = currentAvatar.asImageBitmap(),
                                            contentDescription = "Foto de perfil",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = "Avatar",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = safeData.nickname,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (safeProfile.badgeEnums.isNotEmpty()) {
                                            BadgeRow(badges = safeProfile.badgeEnums, compact = true)
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "NV. ${safeData.level}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentPurpleA855,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MatteSurfaceDark)
                                                .border(1.dp, AccentPurple9333.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MatteSurfaceDark)
                                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Favorite,
                                                contentDescription = "Likes",
                                                tint = AccentPurpleA855,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "${safeData.likes}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary
                                            )
                                        }
                                        Text(
                                            text = titleDef.name,
                                            fontSize = 9.5.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // UID con botón copiar inline
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "UID: ${safeData.uidLabel}",
                                            fontSize = 9.5.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MatteSurfaceDark)
                                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    val copied = copyUidToClipboard(context, safeData.uid)
                                                    feedback = if (copied) "UID copiado: ${safeData.uid}" else "No se pudo copiar."
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                .testTag("profile_copy_uid_btn"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Copiar UID",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text("COPIAR", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        }
                                    }
                                }
                            }

                            // Rango de temporada (BR & DE)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoberRankCard(
                                    modeLabel = "TEMPORADA BR",
                                    rankLabel = safeData.seasonRank,
                                    points = safeData.seasonPoints,
                                    tierColor = Color(safeProfile.rankTierEnum.colorHex),
                                    modifier = Modifier.weight(1f)
                                )
                                SoberRankCard(
                                    modeLabel = "DUELO DE",
                                    rankLabel = safeProfile.duelRankTierEnum.label.ifBlank { "Bronce I" },
                                    points = safeProfile.duelRankPoints.coerceAtLeast(0L),
                                    tierColor = Color(safeProfile.duelRankTierEnum.colorHex),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Stats sobrios (0 en fallback)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatBlock("VICTORIAS", "${safeData.wins}")
                                StatBlock("PARTIDAS", "${safeData.matchesPlayed}")
                                StatBlock("BAJAS", "${safeData.kills}")
                                StatBlock("KDR · %V", "${safeData.kdrFormatted} · ${safeData.winRatePct}%")
                            }

                            // Cuadrícula compacta de insignias / logros destacados
                            SectionHeader("INSIGNIAS Y LOGROS", "${safeProfile.claimedAchievements.size}/60")
                            val featuredAchievements = remember(safeProfile.claimedAchievements, safeProfile.wins, safeProfile.kills) {
                                EvolutionCatalog.achievements60.take(6)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                featuredAchievements.chunked(3).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEachIndexed { idx, ach ->
                                            val progress = EvolutionCatalog.achievementProgress(ach, safeProfile).coerceAtMost(ach.goal)
                                            val unlocked = progress >= ach.goal
                                            val claimed = ach.id in safeProfile.claimedAchievements
                                            val isFeatured = idx == 0 && unlocked
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MatteSurfaceSolid)
                                                    .border(
                                                        1.dp,
                                                        when {
                                                            isFeatured -> CtaYellowClean
                                                            claimed -> HoloGreen.copy(alpha = 0.7f)
                                                            unlocked -> AccentPurpleA855
                                                            else -> MatteBorderSubtle
                                                        },
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable { activeTab = ProfileTab.INSIGNIAS }
                                                    .padding(7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    if (isFeatured) Icons.Default.Star else if (claimed) Icons.Default.CheckCircle else if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                                    contentDescription = ach.title,
                                                    tint = when {
                                                        isFeatured -> CtaYellowClean
                                                        claimed -> HoloGreen
                                                        unlocked -> AccentPurpleA855
                                                        else -> TextSecondary
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = ach.title,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "$progress/${ach.goal}",
                                                    fontSize = 7.5.sp,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileTab.RANGO -> {
                            SectionHeader("RANGO DE TEMPORADA", "${safeData.seasonRank} · ${safeData.seasonPoints} RP")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoberRankCard(
                                    modeLabel = "BR-CLASIFICATORIA",
                                    rankLabel = safeData.seasonRank,
                                    points = safeData.seasonPoints,
                                    tierColor = Color(safeProfile.rankTierEnum.colorHex),
                                    modifier = Modifier.weight(1f)
                                )
                                SoberRankCard(
                                    modeLabel = "DE-CLASIFICATORIA",
                                    rankLabel = safeProfile.duelRankTierEnum.label.ifBlank { "Bronce I" },
                                    points = safeProfile.duelRankPoints.coerceAtLeast(0L),
                                    tierColor = Color(safeProfile.duelRankTierEnum.colorHex),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            RankTier.entries.forEach { tier ->
                                val reachedBr = safeProfile.rankPoints >= tier.minPoints
                                val reachedDe = safeProfile.duelRankPoints >= tier.minPoints
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MatteSurfaceSolid)
                                        .border(
                                            1.dp,
                                            if (reachedBr || reachedDe) AccentPurpleA855.copy(alpha = 0.7f) else MatteBorderSubtle,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Shield, null, tint = Color(tier.colorHex), modifier = Modifier.size(18.dp))
                                        Column {
                                            Text(tier.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            Text("${tier.minPoints}+ RP · +${tier.rewardCoins}M / +${tier.rewardDiamonds}◆", fontSize = 8.5.sp, color = TextSecondary)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("BR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (reachedBr) HoloGreen else TextSecondary)
                                        Text("DE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (reachedDe) AccentPurpleA855 else TextSecondary)
                                        Icon(
                                            if (reachedBr || reachedDe) Icons.Default.CheckCircle else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (reachedBr || reachedDe) HoloGreen else TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        ProfileTab.HISTORIAL -> {
                            SectionHeader("REPETICIONES TÁCTICAS", "${localReplays.size}")
                            if (localReplays.isEmpty()) {
                                EmptyMatteCard("Completa una partida para guardar su línea de tiempo interactiva.")
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    localReplays.forEach { rep ->
                                        val sel = rep.id == selectedReplayId
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (sel) MatteSurfaceSolid else MatteSurfaceDark)
                                                .border(1.dp, if (sel) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                                                .clickable { selectedReplayId = rep.id; replayStepIdx = 0 }
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${if (rep.victory) "WIN" else "FIN"} · ${rep.modeLabel} (${rep.kills}K)",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (sel) TextPrimary else TextSecondary
                                            )
                                        }
                                    }
                                }
                                val activeReplay = localReplays.firstOrNull { it.id == selectedReplayId } ?: localReplays.first()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MatteSurfaceSolid)
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${activeReplay.characterName} · ${activeReplay.mapLabel}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("${activeReplay.durationSec}s · ${activeReplay.kills}K · ${activeReplay.damage} Daño", fontSize = 9.sp, color = TextSecondary)
                                    }
                                    if (activeReplay.events.isNotEmpty()) {
                                        val maxIdx = (activeReplay.events.size - 1).coerceAtLeast(1)
                                        Slider(
                                            value = replayStepIdx.coerceIn(0, maxIdx).toFloat(),
                                            onValueChange = { replayStepIdx = it.toInt() },
                                            valueRange = 0f..maxIdx.toFloat()
                                        )
                                        activeReplay.events.forEachIndexed { idx, ev ->
                                            val highlighted = idx == replayStepIdx
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(if (highlighted) MatteSurfaceDark else Color.Transparent)
                                                    .border(
                                                        1.dp,
                                                        if (highlighted) AccentPurpleA855 else MatteBorderSubtle,
                                                        RoundedCornerShape(5.dp)
                                                    )
                                                    .clickable { replayStepIdx = idx }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("[${ev.timeSec}s] ${ev.type.label}: ${ev.label}", fontSize = 9.sp, color = if (highlighted) TextPrimary else TextSecondary, modifier = Modifier.weight(1f))
                                                if (ev.weaponId.isNotBlank()) {
                                                    Text(GameCatalog.weapon(ev.weaponId).name, fontSize = 8.5.sp, color = AccentPurpleA855, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            SectionHeader("HISTORIAL DE PARTIDAS", "${history.size}")
                            if (history.isEmpty()) {
                                EmptyMatteCard("Juega una partida para registrar tu historial de combate.")
                            } else {
                                history.forEach { rec ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(MatteSurfaceSolid)
                                            .border(
                                                1.dp,
                                                if (rec.victory) HoloGreen.copy(alpha = 0.55f) else MatteBorderSubtle,
                                                RoundedCornerShape(7.dp)
                                            )
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "${if (rec.victory) "VICTORIA" else "DERROTA"} · ${rec.mode}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (rec.victory) HoloGreen else TextPrimary
                                            )
                                            Text("Mapa: ${rec.mapId} · #${rec.placement} · Precisión ${rec.accuracyPct}%", fontSize = 9.sp, color = TextSecondary)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${rec.kills} Kills · ${rec.damage} Daño", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                            Text("${if (rec.rpDelta >= 0) "+" else ""}${rec.rpDelta} RP", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (rec.rpDelta >= 0) CtaYellowClean else TextSecondary)
                                        }
                                    }
                                }
                            }
                        }

                        ProfileTab.INSIGNIAS -> {
                            // Títulos, marcos, vitrina y mascotas equipables
                            SectionHeader("MASCOTA Y ESTILO", "${showcaseSkins.size}/3 vitrina")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("MASCOTAS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EvolutionCatalog.pets.forEach { pet ->
                                        val owned = pet.id in safeProfile.ownedPets || pet.id == "pet_kitsune"
                                        val active = pet.id == selectedPetId
                                        FilterChipPill(
                                            label = if (active) "${pet.name} ✓" else if (owned) pet.name else "${pet.name} 🔒",
                                            selected = active,
                                            enabled = owned
                                        ) { onEquipPet(pet.id) }
                                    }
                                }
                                Text("TÍTULOS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EvolutionCatalog.titles.forEach { t ->
                                        val unlocked = EvolutionCatalog.isTitleUnlocked(t.id, safeProfile)
                                        val active = t.id == selectedTitleId
                                        FilterChipPill(
                                            label = if (unlocked) t.name else "${t.name} 🔒",
                                            selected = active,
                                            enabled = unlocked
                                        ) { onEquipTitle(t.id) }
                                    }
                                }
                                Text("MARCOS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EvolutionCatalog.frames.forEach { f ->
                                        val unlocked = EvolutionCatalog.isFrameUnlocked(f.id, safeProfile)
                                        val active = f.id == selectedFrameId
                                        FilterChipPill(
                                            label = if (unlocked) f.name else "${f.name} 🔒",
                                            selected = active,
                                            enabled = unlocked
                                        ) { onEquipFrame(f.id) }
                                    }
                                }
                                Text("VITRINA DE SKINS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GameCatalog.normalizeOwnedSkins(safeProfile.ownedSkins).forEach { skId ->
                                        val sk = GameCatalog.skin(skId)
                                        val pinned = skId in showcaseSkins
                                        FilterChipPill(
                                            label = if (pinned) "★ ${sk.name}" else sk.name,
                                            selected = pinned
                                        ) { onToggleShowcase(skId) }
                                    }
                                }
                            }

                            // 60 Logros / Insignias
                            val list = remember(achCategory) {
                                if (achCategory == null) EvolutionCatalog.achievements60
                                else EvolutionCatalog.achievements60.filter { it.category == achCategory?.name }
                            }
                            SectionHeader("LOGROS E INSIGNIAS", "${safeProfile.claimedAchievements.size}/60")
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                FilterChipPill("Todos", achCategory == null) { achCategory = null }
                                AchievementCategory.entries.forEach { cat ->
                                    FilterChipPill(cat.label, achCategory == cat) { achCategory = cat }
                                }
                            }
                            list.forEach { ach ->
                                val progress = EvolutionCatalog.achievementProgress(ach, safeProfile).coerceAtMost(ach.goal)
                                val done = progress >= ach.goal
                                val claimed = ach.id in safeProfile.claimedAchievements
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MatteSurfaceSolid)
                                        .border(
                                            1.dp,
                                            if (done && !claimed) CtaYellowClean else MatteBorderSubtle,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(ach.title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("${ach.description} ($progress/${ach.goal})", fontSize = 9.sp, color = TextSecondary)
                                        LinearProgressIndicator(
                                            progress = { (progress.toFloat() / ach.goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                                            color = if (done) HoloGreen else AccentPurpleA855,
                                            trackColor = VoidBlack
                                        )
                                        Text(
                                            "+${ach.rewardCoins}M · +${ach.rewardDiamonds}◆" +
                                                (ach.rewardTitleId?.let { " · Título" } ?: "") +
                                                (ach.rewardFrameId?.let { " · Marco" } ?: ""),
                                            fontSize = 8.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Button(
                                        onClick = { onClaimAchievement(ach) { feedback = it } },
                                        enabled = done && !claimed,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (claimed) MatteSurfaceDark else CtaYellowClean,
                                            contentColor = if (claimed) TextSecondary else VoidBlack
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (claimed) "LISTO" else "RECLAMAR", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        ProfileTab.CUENTA -> {
                            SectionHeader("ESTADO DE CUENTA", if (isGuest) "INVITADO LOCAL" else "VINCULADA")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(safeData.nickname, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("UID: ${safeData.uidLabel}", fontSize = 9.5.sp, color = TextSecondary)
                                    }
                                    val showLinkAccount = false
                                    if (isGuest && showLinkAccount) {
                                        Button(
                                            onClick = onLinkGoogle,
                                            colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("VINCULAR", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                        }
                                    } else if (!isGuest) {
                                        Text("GOOGLE ACTIVO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = HoloGreen)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("CAMBIAR FOTO", fontSize = 9.sp)
                                    }
                                    if (!profile?.avatarBase64.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { onUpdateAvatar(null) { feedback = it } },
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Text("RESTAURAR FOTO", fontSize = 9.sp)
                                        }
                                    }
                                }
                            }

                            // Cambiar nombre
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(15.dp))
                                    Text("CAMBIAR NOMBRE ($renameCostLabel)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = nameInput,
                                        onValueChange = { nameInput = it.take(20) },
                                        label = { Text("Nuevo nombre") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("rename_input")
                                    )
                                    Button(
                                        onClick = { onRename(nameInput) { feedback = it } },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple9333, contentColor = TextPrimary),
                                        modifier = Modifier.height(48.dp).testTag("rename_submit_button")
                                    ) {
                                        Text("GUARDAR", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Resumen rápido de maestrías
                            SectionHeader("MAESTRÍA", "ARMAS Y AGENTES")
                            GameCatalog.weapons.take(4).forEach { w ->
                                val info = EvolutionCatalog.weaponMastery(w, safeProfile)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MatteSurfaceSolid)
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(w.name, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Text("${info.tierLabel} · ${info.kills}/${info.nextTierKills}", fontSize = 8.5.sp, color = TextSecondary)
                                    }
                                    LinearProgressIndicator(
                                        progress = { info.progress },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        color = AccentPurpleA855,
                                        trackColor = VoidBlack
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Crop + Zoom Modal for Photo Picker (sober CyberClub matte)
        val bmp = pendingBitmap
        if (bmp != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.88f))
            ) {
                Surface(
                    color = MatteSurfaceSolid,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, AccentPurpleA855, RoundedCornerShape(10.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("AJUSTAR Y RECORTAR FOTO", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Arrastra para centrar y usa zoom", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clip(CircleShape)
                                .background(VoidBlack)
                                .border(2.dp, AccentPurpleA855, CircleShape)
                                .pointerInput(Unit) {
                                    detectDragGestures { _, dragAmount ->
                                        cropPanX = (cropPanX + dragAmount.x / 180f).coerceIn(-1f, 1f)
                                        cropPanY = (cropPanY + dragAmount.y / 180f).coerceIn(-1f, 1f)
                                    }
                                }
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Vista previa",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = cropZoom,
                                        scaleY = cropZoom,
                                        translationX = cropPanX * 60f,
                                        translationY = cropPanY * 60f
                                    )
                            )
                        }
                        Slider(
                            value = cropZoom,
                            onValueChange = { cropZoom = it },
                            valueRange = 1f..3f,
                            modifier = Modifier.width(220.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { pendingBitmap = null }) {
                                Text("CANCELAR")
                            }
                            Button(
                                onClick = {
                                    val encoded = encodeCroppedAvatar(bmp, cropZoom, cropPanX, cropPanY)
                                    pendingBitmap = null
                                    onUpdateAvatar(encoded) { feedback = it }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack)
                            ) {
                                Text("GUARDAR FOTO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactProfileAction(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(MatteSurfaceDark.copy(alpha = 0.9f))
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(13.dp))
        Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun SoberRankCard(
    modeLabel: String,
    rankLabel: String,
    points: Long,
    tierColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(MatteSurfaceSolid)
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(Icons.Default.Shield, null, tint = tierColor, modifier = Modifier.size(22.dp))
        Column {
            Text(modeLabel, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$rankLabel · $points RP", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = TextPrimary)
        Text(trailing, fontSize = 9.sp, color = AccentPurpleA855, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyMatteCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(MatteSurfaceSolid)
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
            .padding(12.dp)
    ) {
        Text(message, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) MatteSurfaceSolid else MatteSurfaceDark)
            .border(1.dp, if (selected) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(5.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 8.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (!enabled) TextSecondary.copy(alpha = 0.6f) else if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 8.sp, color = TextSecondary)
    }
}
