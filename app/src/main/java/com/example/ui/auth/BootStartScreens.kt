package com.example.ui.auth

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.edit
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.common.ActionGuard
import com.example.ui.common.BootStep
import com.example.ui.common.runBootSequence
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val BOOT_CACHE_PREFS = "cyberclub_boot_cache"
private const val KEY_CACHED_STAGE = "last_boot_ok"

data class ActiveStartAccount(
    val displayLabel: String,
    val subtitle: String,
    val providerTag: String // "GOOGLE", "INVITADO"
)

/**
 * Pantalla de carga real (0–100%) con fondo oscuro mate, viñeteado radial, acentos morado/azul
 * sutiles y timeout con fallback a caché local.
 */
@Composable
fun BootLoadingScreen(
    timeoutMs: Long = 12_000L,
    onBootComplete: () -> Unit
) {
    val context = LocalContext.current
    var rawProgress by remember { mutableFloatStateOf(0f) }
    var stageText by remember { mutableStateOf("Iniciando CyberClub...") }
    var usedFallback by remember { mutableStateOf(false) }

    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "boot_progress"
    )
    val percent = (smoothProgress * 100f).roundToInt().coerceIn(0, 100)

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences(BOOT_CACHE_PREFS, Context.MODE_PRIVATE)
        val steps = listOf(
            BootStep(stageLabel = "Verificando sesión...", weight = 1f) {
                runCatching {
                    FirebaseApp.getApps(context)
                    Firebase.auth.currentUser
                }
                delay(180)
            },
            BootStep(stageLabel = "Cargando configuración...", weight = 1f) {
                runCatching {
                    prefs.getBoolean(KEY_CACHED_STAGE, false)
                    context.resources.getString(R.string.app_name)
                }
                delay(200)
            },
            BootStep(stageLabel = "Cargando HUD...", weight = 1f) {
                runCatching {
                    // Warm lightweight HUD metadata without instantiating GLTFLoader.
                    context.resources.getDrawable(R.drawable.img_lobby_station_bg_1798743668793, context.theme)
                }
                delay(220)
            },
            BootStep(stageLabel = "Listo", weight = 0.5f) {
                prefs.edit { putBoolean(KEY_CACHED_STAGE, true) }
                delay(140)
            }
        )

        runBootSequence(
            steps = steps,
            timeoutMs = timeoutMs,
            onProgress = { p -> rawProgress = p },
            onStage = { s -> stageText = s },
            onFallbackToCache = { usedFallback = true }
        )
        delay(120)
        onBootComplete()
    }

    val inPreview = LocalInspectionMode.current
    val keyArtPreviewPainter = if (inPreview) {
        painterResource(id = R.drawable.img_cyberclub_keyart_1798537746329)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07060D))
            .testTag("boot_loading_screen")
    ) {
        AsyncImage(
            model = R.drawable.img_cyberclub_keyart_1798537746329,
            contentDescription = "Ilustración principal CyberClub Clash Duel PvP",
            placeholder = keyArtPreviewPainter,
            error = keyArtPreviewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Viñeteado oscuro mate y gradiente en el 25% inferior para legibilidad limpia de la barra de carga
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x660F0D1A),
                        0.45f to Color(0x1A0F0D1A),
                        0.72f to Color(0xB80F0D1A),
                        1.0f to Color(0xF50F0D1A)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x550F0D1A),
                            VoidBlack.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "v1.0 · LATAM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )
                Text(
                    text = "CYBERCLUB",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = TextPrimary.copy(alpha = 0.85f)
                )
            }

            // Centro despejado para apreciar el arte principal (duelistas espalda con espalda)
            Spacer(modifier = Modifier.height(1.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (usedFallback) "Caché local activa · Listo" else stageText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$percent%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.testTag("boot_progress_pct")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1A1828))
                        .border(0.5.dp, MatteBorderSubtle, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(smoothProgress.coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AccentPurple9333, AccentPurpleA855, Color(0xFF3B82F6))
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Pantalla de inicio limpia ("TOCA PARA INICIAR" + selector de cuenta Google / Invitado).
 * No instancia GLTFLoader ni duplica listeners al transicionar al Lobby.
 * El UID público nunca se usa como credencial de inicio de sesión (solo amigos y regalos).
 */
@Composable
fun StartScreen(
    activeAccount: ActiveStartAccount?,
    forceShowSelector: Boolean = false,
    onGoogleSignInSuccess: () -> Unit,
    onSelectGuest: () -> Unit,
    onSignOutAccount: () -> Unit,
    onTapToStart: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val transitionGuard = remember { ActionGuard() }

    var showAccountModal by remember(activeAccount, forceShowSelector) {
        mutableStateOf(activeAccount == null || forceShowSelector)
    }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var starting by remember { mutableStateOf(false) }

    fun safeEnterLobby() {
        if (activeAccount == null) {
            showAccountModal = true
            return
        }
        val acquired = transitionGuard.runGuarded("start_enter_lobby") {
            starting = true
            onTapToStart()
        }
        if (!acquired) return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .clickable(
                enabled = !showAccountModal && activeAccount != null && !starting,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { safeEnterLobby() }
            )
            .testTag("start_screen")
    ) {
        // Arte oficial 16:9 de CyberClub (sin montar GLTFLoader para proteger rotación/carga en el lobby)
        val inPreviewStart = LocalInspectionMode.current
        val startKeyArtPainter = if (inPreviewStart) {
            painterResource(id = R.drawable.img_cyberclub_keyart_1798537746329)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_cyberclub_keyart_1798537746329,
            contentDescription = "Ilustración de inicio CyberClub Clash Duel PvP",
            placeholder = startKeyArtPainter,
            error = startKeyArtPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x660F0D1A),
                        0.45f to Color(0x0F0F0D1A),
                        0.72f to Color(0xB80F0D1A),
                        1.0f to Color(0xF50F0D1A)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x440F0D1A),
                            VoidBlack.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Arriba izquierda: versión y región
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MatteSurfaceDark)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34D399))
                )
                Text(
                    text = "v1.0.0 · LATAM",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
            }

            // Arriba derecha: marca CYBERCLUB
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "CYBERCLUB",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.5.sp,
                    color = TextPrimary
                )
                Text(
                    text = "CLASH DUEL PVP",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = AccentPurpleA855
                )
            }

            // Centro libre para destacar a las duelistas de la ilustración principal

            // Abajo izquierda: cápsula de cuenta activa + botón CERRAR SESIÓN
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                        .clickable { showAccountModal = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("start_account_capsule"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Cuenta activa",
                        tint = AccentPurpleA855,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = activeAccount?.displayLabel ?: "Sin sesión",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeAccount?.subtitle ?: "Elegir cuenta",
                            fontSize = 8.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }

                if (activeAccount != null) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable {
                                onSignOutAccount()
                                showAccountModal = true
                            }
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                            .testTag("start_signout_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión",
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "CERRAR SESIÓN",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Abajo centro: TOCA PARA INICIAR
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeAccount != null) CtaYellowClean else MatteSurfaceSolid)
                    .border(
                        1.dp,
                        if (activeAccount != null) CtaYellowClean else AccentPurpleA855,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = !starting) { safeEnterLobby() }
                    .padding(horizontal = 28.dp, vertical = 12.dp)
                    .testTag("start_tap_to_play_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        starting -> "ENTRANDO..."
                        activeAccount == null -> "SELECCIONAR CUENTA"
                        else -> "TOCA PARA INICIAR"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                    color = if (activeAccount != null) VoidBlack else TextPrimary
                )
            }
        }

        // Selector limpio de cuenta (Invitado / Google / UID)
        if (showAccountModal) {
            BackHandler(enabled = activeAccount != null) {
                showAccountModal = false
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(40f)
                    .background(VoidBlack.copy(alpha = 0.82f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp)
                    .testTag("start_account_selector_modal"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MatteSurfaceSolid,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .widthIn(min = 320.dp, max = 420.dp)
                        .border(1.dp, AccentPurpleA855.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SELECCIONAR CUENTA",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Elige cómo entrar a CyberClub",
                                    fontSize = 9.5.sp,
                                    color = TextSecondary
                                )
                            }
                            if (activeAccount != null) {
                                IconButton(onClick = { showAccountModal = false }) {
                                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextPrimary)
                                }
                            }
                        }

                        // Google
                        Button(
                            onClick = {
                                if (authBusy) return@Button
                                authError = null
                                authBusy = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        authBusy = false
                                        showAccountModal = false
                                        onGoogleSignInSuccess()
                                    },
                                    onAuthError = { msg ->
                                        authBusy = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { authBusy = false }
                                )
                            },
                            enabled = !authBusy,
                            shape = RoundedCornerShape(7.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = VoidBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("selector_google_btn")
                        ) {
                            if (authBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = VoidBlack,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Continuar con Google", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        // Invitado
                        OutlinedButton(
                            onClick = {
                                authError = null
                                showAccountModal = false
                                onSelectGuest()
                            },
                            enabled = !authBusy,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("selector_guest_btn")
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Invitado (local)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }

                        Text(
                            text = "Tu UID público es solo para agregar amigos y recibir regalos, nunca para iniciar sesión.",
                            fontSize = 8.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError!!,
                                fontSize = 9.5.sp,
                                color = Color(0xFFEF4444),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
