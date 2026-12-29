package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.BattlePassTier
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

enum class PassTrack(val id: String) {
    FREE("free"),
    PREMIUM("premium")
}

enum class PassRewardKind {
    COIN,
    GEM,
    CRATE,
    AGENT
}

data class PassSeasonOption(
    val seasonId: String,
    val label: String
)

val CYBER_PASS_SEASONS: List<PassSeasonOption> = listOf(
    PassSeasonOption("s1-cyberclub", "Temporada 1 · CyberClub")
)

data class BattlePassState(
    val seasonId: String = "s1-cyberclub",
    val level: Int = 1,
    val xp: Long = 0L,
    val xpPerLevel: Long = GameCatalog.BATTLE_PASS_XP_PER_LEVEL,
    val isPremium: Boolean = false,
    val claimedFree: Set<Int> = emptySet(),
    val claimedPremium: Set<Int> = emptySet(),
    val updatedAt: Long = 0L
)

data class PassRewardSlot(
    val level: Int,
    val track: PassTrack,
    val kind: PassRewardKind,
    val label: String,
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val skinId: String? = null,
    @DrawableRes val agentArtResId: Int? = null
)

data class PassLevelPair(
    val level: Int,
    val free: PassRewardSlot,
    val premium: PassRewardSlot
)

fun resolveBattlePassState(
    profile: UserProfile?,
    seasonId: String = "s1-cyberclub"
): BattlePassState {
    val fallback = BattlePassState(
        seasonId = seasonId,
        level = 1,
        xp = 0L,
        xpPerLevel = GameCatalog.BATTLE_PASS_XP_PER_LEVEL,
        isPremium = false,
        claimedFree = emptySet(),
        claimedPremium = emptySet(),
        updatedAt = 0L
    )
    if (profile == null) return fallback
    return runCatching {
        val safeXpPerLevel = GameCatalog.BATTLE_PASS_XP_PER_LEVEL
        val safeXp = profile.battlePassXp.coerceAtLeast(0L)
        val safeLevel = (1L + (safeXp / safeXpPerLevel)).toInt().coerceIn(1, 50)
        val safeFree = profile.claimedFreeTiers
            .mapNotNull { it.toInt().takeIf { lvl -> lvl in 1..50 } }
            .toSet()
        val safePremium = profile.claimedPremiumTiers
            .mapNotNull { it.toInt().takeIf { lvl -> lvl in 1..50 } }
            .toSet()
        BattlePassState(
            seasonId = seasonId.ifBlank { "s1-cyberclub" },
            level = safeLevel,
            xp = safeXp,
            xpPerLevel = safeXpPerLevel,
            isPremium = profile.battlePassPremium,
            claimedFree = safeFree,
            claimedPremium = safePremium,
            updatedAt = profile.updatedAt?.toDate()?.time ?: 0L
        )
    }.getOrElse { fallback }
}

fun buildBattlePassLevels50(): List<PassLevelPair> {
    return (1..50).map { lvl ->
        val tier = GameCatalog.battlePassTier(lvl)
        val freeKind = when {
            !tier.freeSkinId.isNullOrBlank() -> PassRewardKind.AGENT
            tier.freeDiamonds > 0L -> PassRewardKind.GEM
            tier.freeCoins >= 500L -> PassRewardKind.CRATE
            else -> PassRewardKind.COIN
        }
        val freeArt = when (tier.freeSkinId) {
            "nova_valkyrie" -> R.drawable.img_event_cyber_banner_1798149495750
            else -> null
        }
        val freeSlot = PassRewardSlot(
            level = lvl,
            track = PassTrack.FREE,
            kind = freeKind,
            label = tier.freeLabel,
            coins = tier.freeCoins,
            diamonds = tier.freeDiamonds,
            skinId = tier.freeSkinId,
            agentArtResId = freeArt
        )

        val premKind = when {
            !tier.premiumSkinId.isNullOrBlank() -> PassRewardKind.AGENT
            !tier.premiumGliderId.isNullOrBlank() || !tier.premiumEmoteId.isNullOrBlank() -> PassRewardKind.CRATE
            tier.premiumDiamonds > 0L -> PassRewardKind.GEM
            else -> PassRewardKind.COIN
        }
        val premArt = when (tier.premiumSkinId) {
            "lyra_archmage" -> R.drawable.img_season7_banner_1798520451688
            "shade_demon" -> R.drawable.img_season7_banner_1798520451688
            else -> null
        }
        val premiumSlot = PassRewardSlot(
            level = lvl,
            track = PassTrack.PREMIUM,
            kind = premKind,
            label = tier.premiumLabel,
            coins = tier.premiumCoins,
            diamonds = tier.premiumDiamonds,
            skinId = tier.premiumSkinId,
            agentArtResId = premArt
        )

        PassLevelPair(level = lvl, free = freeSlot, premium = premiumSlot)
    }
}

fun buildBattlePassTierForLevel(level: Int): BattlePassTier =
    GameCatalog.battlePassTier(level)

@Composable
fun CyberBattlePassModal(
    state: BattlePassState?,
    onSelectSeason: ((String) -> Unit)? = null,
    onUpgradePremium: () -> Unit = {},
    onClaimReward: (level: Int, track: PassTrack) -> Unit,
    onDismiss: () -> Unit,
    feedbackMessage: String? = null
) {
    BackHandler(onBack = onDismiss)

    val safeState = remember(state) {
        if (state == null) BattlePassState()
        else state.copy(
            seasonId = state.seasonId.ifBlank { "s1-cyberclub" },
            level = state.level.coerceIn(1, 50),
            xp = state.xp.coerceAtLeast(0L),
            xpPerLevel = state.xpPerLevel.coerceAtLeast(1L)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(VoidBlack.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("battle_pass_modal_overlay")
    ) {
        CyberBattlePassContent(
            state = safeState,
            showCloseButton = true,
            feedbackMessage = feedbackMessage,
            onSelectSeason = onSelectSeason,
            onUpgradePremium = onUpgradePremium,
            onClaimReward = onClaimReward,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(MatteSurfaceSolid)
                .border(1.dp, AccentPurple9333.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                .padding(12.dp)
        )
    }
}

@Composable
fun CyberBattlePassContent(
    state: BattlePassState?,
    showCloseButton: Boolean = true,
    feedbackMessage: String? = null,
    onSelectSeason: ((String) -> Unit)? = null,
    onUpgradePremium: () -> Unit = {},
    onClaimReward: (level: Int, track: PassTrack) -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeState = remember(state) {
        if (state == null) BattlePassState()
        else state.copy(
            seasonId = state.seasonId.ifBlank { "s1-cyberclub" },
            level = state.level.coerceIn(1, 50),
            xp = state.xp.coerceAtLeast(0L),
            xpPerLevel = state.xpPerLevel.coerceAtLeast(1L)
        )
    }

    var pendingClaims by remember { mutableStateOf(emptySet<String>()) }
    var localNotice by remember { mutableStateOf<String?>(null) }

    val levels = remember { buildBattlePassLevels50() }
    val listState = rememberLazyListState()

    // Clear in-flight lock once the level appears in claimed sets from repo/Firestore.
    LaunchedEffect(safeState.claimedFree, safeState.claimedPremium) {
        if (pendingClaims.isNotEmpty()) {
            pendingClaims = pendingClaims.filterNot { key ->
                val parts = key.split(":")
                val track = parts.getOrNull(0)
                val lvl = parts.getOrNull(1)?.toIntOrNull() ?: return@filterNot true
                when (track) {
                    PassTrack.FREE.id -> lvl in safeState.claimedFree
                    PassTrack.PREMIUM.id -> lvl in safeState.claimedPremium
                    else -> true
                }
            }.toSet()
        }
    }

    // Also clear local notice when external feedback arrives.
    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            localNotice = feedbackMessage
            // Allow retry on rejected claims if state hasn't marked them claimed.
            pendingClaims = pendingClaims.filterNot { key ->
                val parts = key.split(":")
                val track = parts.getOrNull(0)
                val lvl = parts.getOrNull(1)?.toIntOrNull() ?: return@filterNot true
                when (track) {
                    PassTrack.FREE.id -> lvl !in safeState.claimedFree
                    PassTrack.PREMIUM.id -> lvl !in safeState.claimedPremium
                    else -> true
                }
            }.toSet()
        }
    }

    LaunchedEffect(safeState.level) {
        val target = (safeState.level - 2).coerceIn(0, 49)
        if (target > 0) listState.scrollToItem(target)
    }

    val xpInLevel = (safeState.xp % safeState.xpPerLevel).coerceIn(0L, safeState.xpPerLevel)
    val xpProgress = (xpInLevel.toFloat() / safeState.xpPerLevel.toFloat()).coerceIn(0f, 1f)
    val seasonOption = CYBER_PASS_SEASONS.first()

    fun attemptClaim(level: Int, track: PassTrack) {
        if (level > safeState.level) {
            localNotice = "Alcanza el nivel $level para desbloquear."
            return
        }
        if (track == PassTrack.PREMIUM && !safeState.isPremium) {
            localNotice = "Mejora a Premium para reclamar esta fila."
            return
        }
        val alreadyClaimed = if (track == PassTrack.PREMIUM) {
            level in safeState.claimedPremium
        } else {
            level in safeState.claimedFree
        }
        if (alreadyClaimed) return

        val key = "${track.id}:$level"
        if (key in pendingClaims) return

        pendingClaims = pendingClaims + key
        onClaimReward(level, track)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // === 1. CABECERA DEL PASE ===
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Icono #ic-pass-crest + Título + Selector de temporada
            Image(
                painter = painterResource(id = R.drawable.ic_pass_crest),
                contentDescription = "Escudo Pase de Batalla",
                modifier = Modifier.size(28.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PASE DE BATALLA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    // Badge de temporada única
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("battle_pass_season_badge")
                    ) {
                        Text(
                            text = "TEMPORADA 1 · CYBERCLUB",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentPurpleA855,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = localNotice ?: "NIVEL ${safeState.level} / 50 · 1500 XP por nivel",
                    fontSize = 9.5.sp,
                    color = if (localNotice != null) NeonCyan else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.weight(1f))

            // Nivel actual + Barra de XP (xp / xpPerLevel)
            Row(
                modifier = Modifier
                    .width(176.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MatteSurfaceDark)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(VoidBlack)
                        .border(1.dp, AccentPurpleA855, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${safeState.level}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("NV.${safeState.level}", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = AccentPurpleA855)
                        Text("$xpInLevel / 1500 XP", fontSize = 8.5.sp, color = TextSecondary, maxLines = 1)
                    }
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AccentPurpleA855,
                        trackColor = VoidBlack
                    )
                }
            }

            // Botón MEJORAR A PREMIUM (#ic-pass-crown en amarillo #facc15)
            if (!safeState.isPremium) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CtaYellowClean)
                        .clickable(onClick = onUpgradePremium)
                        .padding(horizontal = 10.dp)
                        .testTag("battle_pass_upgrade_premium_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pass_crown),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(VoidBlack),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "PREMIUM · 499 ◆",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = VoidBlack,
                        maxLines = 1
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, AccentPurpleA855, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pass_crown),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(CtaYellowClean),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "PREMIUM ACTIVO",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CtaYellowClean,
                        maxLines = 1
                    )
                }
            }

            if (showCloseButton) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                        .testTag("battle_pass_modal_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar Pase de Batalla", tint = TextPrimary)
                }
            }
        }

        // === 2. CARRIL HORIZONTAL SCROLLABLE (NIVELES 1 A 50) ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cabecera fija de filas alineada con las tarjetas
            Column(
                modifier = Modifier
                    .width(68.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Espacio alineado al indicador superior de nivel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("NIVEL", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                }
                // Rótulo fila superior = PREMIUM
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MatteSurfaceDark)
                        .border(
                            1.dp,
                            if (safeState.isPremium) AccentPurpleA855 else MatteBorderSubtle,
                            RoundedCornerShape(7.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pass_crown),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(if (safeState.isPremium) CtaYellowClean else AccentPurpleA855),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "PREMIUM",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = if (safeState.isPremium) AccentPurpleA855 else TextSecondary
                        )
                    }
                }
                // Rótulo fila inferior = FREE
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "FREE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
            }

            // Carril scrollable horizontal de niveles 1..50
            LazyRow(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("battle_pass_horizontal_lane"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(levels, key = { it.level }) { pair ->
                    val levelUnlocked = pair.level <= safeState.level
                    val premClaimed = pair.level in safeState.claimedPremium
                    val freeClaimed = pair.level in safeState.claimedFree
                    val premPending = "${PassTrack.PREMIUM.id}:${pair.level}" in pendingClaims
                    val freePending = "${PassTrack.FREE.id}:${pair.level}" in pendingClaims

                    Column(
                        modifier = Modifier
                            .width(106.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Indicador superior de nivel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (levelUnlocked) AccentPurple9333.copy(alpha = 0.28f) else MatteSurfaceDark)
                                .border(
                                    1.dp,
                                    if (levelUnlocked) AccentPurpleA855 else MatteBorderSubtle,
                                    RoundedCornerShape(4.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "NV. ${pair.level}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = if (levelUnlocked) TextPrimary else TextSecondary
                            )
                        }

                        // Fila superior: PREMIUM
                        PassRewardCard(
                            slot = pair.premium,
                            levelUnlocked = levelUnlocked,
                            isPremiumActive = safeState.isPremium,
                            isClaimed = premClaimed,
                            isPending = premPending,
                            onClick = { attemptClaim(pair.level, PassTrack.PREMIUM) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        // Fila inferior: FREE
                        PassRewardCard(
                            slot = pair.free,
                            levelUnlocked = levelUnlocked,
                            isPremiumActive = true,
                            isClaimed = freeClaimed,
                            isPending = freePending,
                            onClick = { attemptClaim(pair.level, PassTrack.FREE) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassRewardCard(
    slot: PassRewardSlot,
    levelUnlocked: Boolean,
    isPremiumActive: Boolean,
    isClaimed: Boolean,
    isPending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPremiumRow = slot.track == PassTrack.PREMIUM
    val unlocked = levelUnlocked && isPremiumActive
    val canClaim = unlocked && !isClaimed && !isPending

    val borderColor = when {
        isClaimed -> Color(0xFF22C55E)
        isPremiumRow && isPremiumActive -> AccentPurpleA855
        canClaim -> NeonCyan
        else -> MatteBorderSubtle
    }
    val cardBg = when {
        isClaimed -> Color(0xFF0D1D14)
        isPremiumRow && isPremiumActive -> Color(0xFF1A1229)
        else -> MatteSurfaceDark
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(enabled = !isClaimed && !isPending, onClick = onClick)
            .alpha(if (!unlocked && !isClaimed) 0.72f else 1f)
            .testTag("pass_card_${slot.track.id}_${slot.level}")
    ) {
        if (slot.kind == PassRewardKind.AGENT && slot.agentArtResId != null) {
            Image(
                painter = painterResource(id = slot.agentArtResId),
                contentDescription = slot.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to VoidBlack.copy(alpha = 0.55f),
                            1.0f to VoidBlack.copy(alpha = 0.90f)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Encabezado tarjeta: número de nivel + estado (#ic-pass-check / #ic-pass-lock)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "NV.${slot.level}",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPremiumRow && isPremiumActive) AccentPurpleA855 else TextSecondary
                )
                when {
                    isClaimed -> Image(
                        painter = painterResource(id = R.drawable.ic_pass_check),
                        contentDescription = "Reclamado",
                        modifier = Modifier.size(14.dp)
                    )
                    !unlocked -> Image(
                        painter = painterResource(id = R.drawable.ic_pass_lock),
                        contentDescription = "Bloqueado",
                        colorFilter = ColorFilter.tint(TextSecondary),
                        modifier = Modifier.size(13.dp)
                    )
                    else -> Spacer(Modifier.size(13.dp))
                }
            }

            // Icono de recompensa (#ic-pass-coin, #ic-pass-gem, #ic-pass-crate o arte de agente)
            when (slot.kind) {
                PassRewardKind.COIN -> Image(
                    painter = painterResource(id = R.drawable.ic_pass_coin),
                    contentDescription = "Monedas",
                    modifier = Modifier.size(28.dp)
                )
                PassRewardKind.GEM -> Image(
                    painter = painterResource(id = R.drawable.ic_pass_gem),
                    contentDescription = "Gemas",
                    modifier = Modifier.size(28.dp)
                )
                PassRewardKind.CRATE -> Image(
                    painter = painterResource(id = R.drawable.ic_pass_crate),
                    contentDescription = "Caja",
                    modifier = Modifier.size(28.dp)
                )
                PassRewardKind.AGENT -> Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, if (isPremiumRow) AccentPurpleA855 else NeonCyan, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            id = slot.agentArtResId ?: R.drawable.img_cyberclub_icon_1798149494407
                        ),
                        contentDescription = slot.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Etiqueta y acción
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = slot.label,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val statusLabel = when {
                    isClaimed -> "RECLAMADO"
                    isPending -> "ENVIANDO..."
                    canClaim -> "RECLAMAR"
                    isPremiumRow && !isPremiumActive -> "PREMIUM"
                    else -> "BLOQUEADO"
                }
                val statusColor = when {
                    isClaimed -> Color(0xFF22C55E)
                    canClaim -> CtaYellowClean
                    isPremiumRow && !isPremiumActive -> AccentPurpleA855
                    else -> TextSecondary
                }
                Text(
                    text = statusLabel,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    color = statusColor,
                    maxLines = 1
                )
            }
        }
    }
}
