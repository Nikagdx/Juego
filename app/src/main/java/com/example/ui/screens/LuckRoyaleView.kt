package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UserProfile
import com.example.ui.common.ActionGuard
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

data class RoyalePrize(
    val id: String,
    val label: String,
    val rarityLabel: String,
    val rarityColorHex: Long,
    val isGrandPrize: Boolean = false,
    @DrawableRes val imageResId: Int = R.drawable.ic_shop_item_default,
    val isVectorArt: Boolean = true
)

data class RoyaleAttribute(
    val label: String,
    val value: Int // 0..100
)

data class RoyaleBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val spinCostDiamonds: Long,
    val fiveSpinCostDiamonds: Long,
    val supportsExclusion: Boolean,
    @DrawableRes val bannerResId: Int,
    val featuredName: String,
    val attributes: List<RoyaleAttribute>,
    val prizes: List<RoyalePrize>,
    @DrawableRes val featuredResId: Int = bannerResId
)

data class RoyaleSpinResult(
    val bannerId: String,
    val prizeIds: List<String>,
    val summary: String,
    val isError: Boolean = false
)

data class RoyalePrizeReward(
    val prizeId: String,
    val bonusCoins: Long = 0L,
    val bonusDiamonds: Long = 0L,
    val tier5Items: Map<String, List<String>> = emptyMap(),
    val tier4Items: Map<String, List<String>> = emptyMap(),
    val isCoinConverted: Boolean = false,
    val conversionBadge: String? = null
)

object RoyaleRewardCatalog {
    private val rewards: Map<String, RoyalePrizeReward> = listOf(
        // Banner 1: Ruleta Mágica
        RoyalePrizeReward("rp_aegis_rifle", tier4Items = mapOf("ownedWeapons" to listOf("aegis_rifle"))),
        RoyalePrizeReward("rp_nova_wing", tier5Items = mapOf("ownedGliders" to listOf("glider_nova"))),
        RoyalePrizeReward("rp_crate_elite", bonusCoins = 650L, isCoinConverted = true, conversionBadge = "= +650 M"),
        RoyalePrizeReward("rp_pack_react", tier5Items = mapOf("ownedBackpacks" to listOf("pack_react"))),
        RoyalePrizeReward("rp_emote_win", tier5Items = mapOf("ownedEmotes" to listOf("victory_blade"))),
        RoyalePrizeReward("rp_coins_500", bonusCoins = 500L),
        RoyalePrizeReward("rp_tokens_15", bonusCoins = 150L, isCoinConverted = true, conversionBadge = "= +150 M"),
        RoyalePrizeReward("rp_gems_20", bonusDiamonds = 20L),

        // Banner 2: Arma Evolutiva
        RoyalePrizeReward("rp_eclipse_smg", tier4Items = mapOf("ownedWeapons" to listOf("eclipse_smg"))),
        RoyalePrizeReward("rp_token_evo_5", bonusCoins = 900L, isCoinConverted = true, conversionBadge = "= +900 M"),
        RoyalePrizeReward("rp_crate_evo", bonusCoins = 750L, isCoinConverted = true, conversionBadge = "= +750 M"),
        RoyalePrizeReward("rp_visor_cyber", tier5Items = mapOf("ownedAccessories" to listOf("visor_neon"))),
        RoyalePrizeReward("rp_coins_800", bonusCoins = 800L),
        RoyalePrizeReward("rp_tokens_25", bonusCoins = 250L, isCoinConverted = true, conversionBadge = "= +250 M"),
        RoyalePrizeReward("rp_gems_35", bonusDiamonds = 35L),
        RoyalePrizeReward("rp_frame_evo", tier5Items = mapOf("unlockedFrames" to listOf("frame_golden_eclipse"))),

        // Banner 3: Agentes Élite
        RoyalePrizeReward(
            "rp_noctis_pack",
            tier5Items = mapOf("ownedBackpacks" to listOf("pack_holo")),
            tier4Items = mapOf("ownedSkins" to listOf("shade_demon"))
        ),
        RoyalePrizeReward("rp_pet_shadow", tier5Items = mapOf("ownedPets" to listOf("pet_wolf"))),
        RoyalePrizeReward("rp_crate_agent", bonusCoins = 700L, isCoinConverted = true, conversionBadge = "= +700 M"),
        RoyalePrizeReward("rp_emote_bow", tier5Items = mapOf("ownedEmotes" to listOf("shadow_bow"))),
        RoyalePrizeReward("rp_banner_moon", tier5Items = mapOf("unlockedFrames" to listOf("frame_lunar_moon"))),
        RoyalePrizeReward("rp_coins_600", bonusCoins = 600L),
        RoyalePrizeReward("rp_tokens_20", bonusCoins = 200L, isCoinConverted = true, conversionBadge = "= +200 M"),
        RoyalePrizeReward("rp_gems_25", bonusDiamonds = 25L)
    ).associateBy { it.prizeId }

    fun rewardFor(prizeId: String): RoyalePrizeReward? = rewards[prizeId]

    fun conversionLabel(prizeId: String): String? = rewards[prizeId]?.takeIf { it.isCoinConverted }?.conversionBadge

    fun ownedPrizeIds(profile: UserProfile?): Set<String> {
        if (profile == null) return emptySet()
        return buildSet {
            if ("aegis_rifle" in profile.ownedWeapons) add("rp_aegis_rifle")
            if ("glider_nova" in profile.ownedGliders) add("rp_nova_wing")
            if ("pack_react" in profile.ownedBackpacks) add("rp_pack_react")
            if ("victory_blade" in profile.ownedEmotes) add("rp_emote_win")
            if ("eclipse_smg" in profile.ownedWeapons) add("rp_eclipse_smg")
            if ("visor_neon" in profile.ownedAccessories) add("rp_visor_cyber")
            if ("frame_golden_eclipse" in profile.unlockedFrames) add("rp_frame_evo")
            if ("shade_demon" in profile.ownedSkins) add("rp_noctis_pack")
            if ("pet_wolf" in profile.ownedPets) add("rp_pet_shadow")
            if ("shadow_bow" in profile.ownedEmotes) add("rp_emote_bow")
            if ("frame_lunar_moon" in profile.unlockedFrames) add("rp_banner_moon")
        }
    }
}

val DEFAULT_ROYALE_BANNERS: List<RoyaleBanner> = listOf(
    RoyaleBanner(
        id = "royale_magic_aegis",
        title = "RULETA MÁGICA",
        subtitle = "Elimina 2 premios y gira",
        spinCostDiamonds = 29L,
        fiveSpinCostDiamonds = 129L,
        supportsExclusion = true,
        bannerResId = R.drawable.img_season7_banner_1798520451688,
        featuredResId = R.drawable.img_royale_aegis_rifle_1798575052703,
        featuredName = "Rifle Égida de Plata",
        attributes = listOf(
            RoyaleAttribute("DAÑO", 86),
            RoyaleAttribute("CADENCIA", 74),
            RoyaleAttribute("RANGO", 82),
            RoyaleAttribute("ESTABILIDAD", 79)
        ),
        prizes = listOf(
            RoyalePrize(
                id = "rp_aegis_rifle",
                label = "Rifle Égida",
                rarityLabel = "MÍTICO",
                rarityColorHex = 0xFFFACC15,
                isGrandPrize = true,
                imageResId = R.drawable.img_royale_aegis_rifle_1798575052703,
                isVectorArt = false
            ),
            RoyalePrize(
                id = "rp_nova_wing",
                label = "Ala Nova",
                rarityLabel = "LEGENDARIO",
                rarityColorHex = 0xFFA855F7,
                imageResId = R.drawable.ic_shop_glider,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_crate_elite",
                label = "Caja Élite",
                rarityLabel = "ÉPICO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_shop_crate,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_pack_react",
                label = "Mochila Reactor",
                rarityLabel = "ÉPICO",
                rarityColorHex = 0xFFA855F7,
                imageResId = R.drawable.ic_shop_backpack,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_emote_win",
                label = "Emote Victoria",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF60A5FA,
                imageResId = R.drawable.ic_shop_emote,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_coins_500",
                label = "500 Monedas",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_pass_coin,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_tokens_15",
                label = "15 Tokens",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_shop_token,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_gems_20",
                label = "20 Gemas",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_pass_gem,
                isVectorArt = true
            )
        )
    ),
    RoyaleBanner(
        id = "royale_evo_arms",
        title = "ARMA EVOLUTIVA",
        subtitle = "Aspecto legendario NV.1–7",
        spinCostDiamonds = 39L,
        fiveSpinCostDiamonds = 179L,
        supportsExclusion = false,
        bannerResId = R.drawable.img_event_cyber_banner_1798149495750,
        featuredResId = R.drawable.img_royale_eclipse_smg_1798575051941,
        featuredName = "SMG Eclipse Carmesí",
        attributes = listOf(
            RoyaleAttribute("DAÑO", 78),
            RoyaleAttribute("CADENCIA", 94),
            RoyaleAttribute("RANGO", 68),
            RoyaleAttribute("ESTABILIDAD", 84)
        ),
        prizes = listOf(
            RoyalePrize(
                id = "rp_eclipse_smg",
                label = "SMG Eclipse",
                rarityLabel = "MÍTICO",
                rarityColorHex = 0xFFFACC15,
                isGrandPrize = true,
                imageResId = R.drawable.img_royale_eclipse_smg_1798575051941,
                isVectorArt = false
            ),
            RoyalePrize(
                id = "rp_token_evo_5",
                label = "5 Token Evo",
                rarityLabel = "LEGENDARIO",
                rarityColorHex = 0xFFA855F7,
                imageResId = R.drawable.ic_shop_token,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_crate_evo",
                label = "Caja Evolutiva",
                rarityLabel = "ÉPICO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_pass_crate,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_visor_cyber",
                label = "Visor Cyber",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF60A5FA,
                imageResId = R.drawable.ic_shop_skin_kami,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_coins_800",
                label = "800 Monedas",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_pass_coin,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_tokens_25",
                label = "25 Tokens",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_shop_token,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_gems_35",
                label = "35 Gemas",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_pass_gem,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_frame_evo",
                label = "Marco Eclipse",
                rarityLabel = "ÉPICO",
                rarityColorHex = 0xFFA855F7,
                imageResId = R.drawable.ic_pass_crest,
                isVectorArt = true
            )
        )
    ),
    RoyaleBanner(
        id = "royale_elite_agents",
        title = "AGENTES ÉLITE",
        subtitle = "Aspectos tácticos limitados",
        spinCostDiamonds = 35L,
        fiveSpinCostDiamonds = 159L,
        supportsExclusion = true,
        bannerResId = R.drawable.img_login_moon_city_1798520452283,
        featuredResId = R.drawable.img_royale_noctis_pack_1798575052062,
        featuredName = "Pack Operador Noctis",
        attributes = listOf(
            RoyaleAttribute("RAREZA", 95),
            RoyaleAttribute("SIGILO", 88),
            RoyaleAttribute("MOVILIDAD", 81),
            RoyaleAttribute("ESTILO", 92)
        ),
        prizes = listOf(
            RoyalePrize(
                id = "rp_noctis_pack",
                label = "Pack Noctis",
                rarityLabel = "MÍTICO",
                rarityColorHex = 0xFFFACC15,
                isGrandPrize = true,
                imageResId = R.drawable.img_royale_noctis_pack_1798575052062,
                isVectorArt = false
            ),
            RoyalePrize(
                id = "rp_pet_shadow",
                label = "Mascota Sombra",
                rarityLabel = "LEGENDARIO",
                rarityColorHex = 0xFFA855F7,
                imageResId = R.drawable.ic_shop_pet_wolf,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_crate_agent",
                label = "Caja Agente",
                rarityLabel = "ÉPICO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_shop_crate,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_emote_bow",
                label = "Emote Ninja",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF60A5FA,
                imageResId = R.drawable.ic_shop_emote,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_banner_moon",
                label = "Banner Lunar",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF60A5FA,
                imageResId = R.drawable.img_login_moon_city_1798520452283,
                isVectorArt = false
            ),
            RoyalePrize(
                id = "rp_coins_600",
                label = "600 Monedas",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_pass_coin,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_tokens_20",
                label = "20 Tokens",
                rarityLabel = "COMÚN",
                rarityColorHex = 0xFF94A3B8,
                imageResId = R.drawable.ic_shop_token,
                isVectorArt = true
            ),
            RoyalePrize(
                id = "rp_gems_25",
                label = "25 Gemas",
                rarityLabel = "RARO",
                rarityColorHex = 0xFF00E5FF,
                imageResId = R.drawable.ic_pass_gem,
                isVectorArt = true
            )
        )
    )
)

private fun prizeDropWeight(prize: RoyalePrize): Int = when {
    prize.isGrandPrize || prize.rarityLabel.equals("MÍTICO", ignoreCase = true) -> 2
    prize.rarityLabel.equals("LEGENDARIO", ignoreCase = true) -> 4
    prize.rarityLabel.equals("ÉPICO", ignoreCase = true) -> 10
    prize.rarityLabel.equals("RARO", ignoreCase = true) -> 22
    else -> 55
}

@Composable
private fun RoyaleArtwork(
    @DrawableRes resId: Int,
    isVectorArt: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (isVectorArt) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        val previewPainter = if (LocalInspectionMode.current) painterResource(id = resId) else null
        AsyncImage(
            model = resId,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun LuckRoyaleView(
    banners: List<RoyaleBanner> = DEFAULT_ROYALE_BANNERS,
    diamondsBalance: Long = 0L,
    ownedIds: Set<String> = emptySet(),
    savedWonIds: Set<String> = emptySet(),
    savedExcludedByBanner: Map<String, List<String>> = emptyMap(),
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onSaveExclusions: ((bannerId: String, excludedIds: List<String>, onDone: (String?) -> Unit) -> Unit)? = null,
    onResetBanner: ((bannerId: String, onDone: (String?) -> Unit) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)

    val safeBanners = remember(banners) { banners }
    if (safeBanners.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MatteSurfaceDark)
                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(10.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin ruletas activas en este momento.",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    val spinGuard = remember { ActionGuard() }

    var selectedBannerId by remember(safeBanners) { mutableStateOf(safeBanners.first().id) }
    val banner = remember(safeBanners, selectedBannerId) {
        safeBanners.firstOrNull { it.id == selectedBannerId } ?: safeBanners.first()
    }

    // Optimistic local overrides layered over persisted Firebase state
    var excludedDraftByBanner by remember { mutableStateOf(emptyMap<String, Set<String>>()) }
    var confirmedExcludedByBanner by remember { mutableStateOf(emptyMap<String, Set<String>>()) }
    var wonByBanner by remember { mutableStateOf(emptyMap<String, Set<String>>()) }
    var statusByBanner by remember { mutableStateOf(emptyMap<String, String>()) }
    var errorByBanner by remember { mutableStateOf(emptyMap<String, Boolean>()) }

    var spinInFlight by remember { mutableStateOf(false) }
    var highlightedPrizeId by remember { mutableStateOf<String?>(null) }
    var showProbabilityDialog by remember { mutableStateOf(false) }
    var wonPopupData by remember { mutableStateOf<Pair<List<RoyalePrize>, String>?>(null) }

    val bannerPrizeIds = remember(banner.prizes) { banner.prizes.map { it.id }.toSet() }
    val excludedDraft = excludedDraftByBanner[banner.id].orEmpty().intersect(bannerPrizeIds)
    val cloudExcluded = remember(savedExcludedByBanner, banner.id, bannerPrizeIds) {
        savedExcludedByBanner[banner.id]?.toSet().orEmpty().intersect(bannerPrizeIds)
    }
    val confirmedExcluded = (confirmedExcludedByBanner[banner.id] ?: cloudExcluded).intersect(bannerPrizeIds)
    val cloudWonBoardOnly = remember(savedWonIds, bannerPrizeIds) {
        savedWonIds.intersect(bannerPrizeIds)
    }
    val boardWonIds = (wonByBanner[banner.id] ?: cloudWonBoardOnly).intersect(bannerPrizeIds)
    val wonPrizeIds = (boardWonIds + ownedIds).intersect(bannerPrizeIds)

    val exclusionsLocked = !banner.supportsExclusion || confirmedExcluded.size >= 2
    val remainingPool = remember(banner.prizes, confirmedExcluded, wonPrizeIds) {
        banner.prizes.filter { it.id !in confirmedExcluded && it.id !in wonPrizeIds }
    }
    val statusText = statusByBanner[banner.id]
    val isErrorStatus = errorByBanner[banner.id] == true

    fun setStatus(text: String, isError: Boolean = false) {
        statusByBanner = statusByBanner + (banner.id to text)
        errorByBanner = errorByBanner + (banner.id to isError)
    }

    fun confirmExclusions() {
        if (spinInFlight || excludedDraft.size != 2) return
        val activeBannerId = banner.id
        val picked = excludedDraft
        confirmedExcludedByBanner = confirmedExcludedByBanner + (activeBannerId to picked)
        if (onSaveExclusions != null) {
            setStatus("Guardando exclusiones...", isError = false)
            onSaveExclusions(activeBannerId, picked.toList()) { err ->
                if (err != null) {
                    confirmedExcludedByBanner = confirmedExcludedByBanner - activeBannerId
                    statusByBanner = statusByBanner + (activeBannerId to err)
                    errorByBanner = errorByBanner + (activeBannerId to true)
                } else {
                    statusByBanner = statusByBanner + (activeBannerId to "2 ítems eliminados. ¡Pulsa 1 GIRO o 5 GIROS!")
                    errorByBanner = errorByBanner + (activeBannerId to false)
                }
            }
        } else {
            setStatus("2 ítems eliminados. ¡Pulsa 1 GIRO o 5 GIROS!")
        }
    }

    fun editExclusions() {
        if (spinInFlight) return
        val activeBannerId = banner.id
        val prevConfirmed = confirmedExcludedByBanner[activeBannerId]
        confirmedExcludedByBanner = confirmedExcludedByBanner + (activeBannerId to emptySet())
        if (onSaveExclusions != null) {
            onSaveExclusions(activeBannerId, emptyList()) { err ->
                if (err != null) {
                    confirmedExcludedByBanner = if (prevConfirmed != null) {
                        confirmedExcludedByBanner + (activeBannerId to prevConfirmed)
                    } else {
                        confirmedExcludedByBanner - activeBannerId
                    }
                    statusByBanner = statusByBanner + (activeBannerId to err)
                    errorByBanner = errorByBanner + (activeBannerId to true)
                } else {
                    statusByBanner = statusByBanner + (activeBannerId to "Elige nuevamente 2 premios para eliminar.")
                    errorByBanner = errorByBanner + (activeBannerId to false)
                }
            }
        } else {
            setStatus("Elige nuevamente 2 premios para eliminar.")
        }
    }

    fun resetBannerBoard() {
        if (spinInFlight) return
        val activeBannerId = banner.id
        val prevConfirmed = confirmedExcludedByBanner[activeBannerId]
        val prevWon = wonByBanner[activeBannerId]
        excludedDraftByBanner = excludedDraftByBanner - activeBannerId
        confirmedExcludedByBanner = confirmedExcludedByBanner + (activeBannerId to emptySet())
        wonByBanner = wonByBanner + (activeBannerId to emptySet())
        highlightedPrizeId = null
        if (onResetBanner != null) {
            setStatus("Reiniciando ruleta en Firebase...", isError = false)
            onResetBanner(activeBannerId) { err ->
                if (err != null) {
                    confirmedExcludedByBanner = if (prevConfirmed != null) {
                        confirmedExcludedByBanner + (activeBannerId to prevConfirmed)
                    } else {
                        confirmedExcludedByBanner - activeBannerId
                    }
                    wonByBanner = if (prevWon != null) {
                        wonByBanner + (activeBannerId to prevWon)
                    } else {
                        wonByBanner - activeBannerId
                    }
                    statusByBanner = statusByBanner + (activeBannerId to err)
                    errorByBanner = errorByBanner + (activeBannerId to true)
                } else {
                    statusByBanner = statusByBanner + (
                        activeBannerId to if (banner.supportsExclusion) {
                            "Tablero reiniciado. Elige 2 premios para eliminar."
                        } else {
                            "Tablero reiniciado. ¡Listo para girar!"
                        }
                        )
                    errorByBanner = errorByBanner + (activeBannerId to false)
                }
            }
        } else {
            setStatus(
                if (banner.supportsExclusion) {
                    "Tablero reiniciado. Elige 2 premios para eliminar."
                } else {
                    "Tablero reiniciado. ¡Listo para girar!"
                }
            )
        }
    }

    fun triggerSpin(count: Int) {
        if (spinInFlight) return
        if (!exclusionsLocked) {
            setStatus("Primero toca 2 premios para eliminar (${excludedDraft.size}/2) y pulsa CONFIRMAR.", isError = true)
            return
        }
        if (remainingPool.isEmpty()) {
            setStatus("Ya obtuviste todos los premios. Pulsa REINICIAR.", isError = true)
            return
        }
        val cost = if (count >= 5) banner.fiveSpinCostDiamonds else banner.spinCostDiamonds
        if (diamondsBalance < cost) {
            setStatus("Necesitas $cost Gemas para girar (tienes $diamondsBalance).", isError = true)
            return
        }
        val guardKey = "spin_${banner.id}"
        if (!spinGuard.tryAcquire(guardKey)) return
        spinInFlight = true
        setStatus("Girando ruleta...", isError = false)

        val activeBannerId = banner.id
        val snapshotPrizes = banner.prizes
        val snapshotPool = remainingPool.toList()
        val snapshotExcluded = (confirmedExcluded + wonPrizeIds).toList()
        val baseWonAtSpinStart = wonPrizeIds

        if (onSpinRoyale != null) {
            onSpinRoyale(activeBannerId, count, snapshotExcluded) { res ->
                scope.launch {
                    if (res != null && !res.isError && res.prizeIds.isNotEmpty()) {
                        val targetId = res.prizeIds.last()
                        runWheelHighlightAnimation(snapshotPool.map { it.id }, targetId) { activeId ->
                            highlightedPrizeId = activeId
                        }
                        val updated = (wonByBanner[activeBannerId] ?: baseWonAtSpinStart) + res.prizeIds
                        wonByBanner = wonByBanner + (activeBannerId to updated)
                        statusByBanner = statusByBanner + (activeBannerId to res.summary)
                        errorByBanner = errorByBanner + (activeBannerId to false)
                        highlightedPrizeId = targetId
                        val wonObjs = res.prizeIds.mapNotNull { pid -> snapshotPrizes.firstOrNull { it.id == pid } }
                        if (wonObjs.isNotEmpty()) {
                            wonPopupData = wonObjs to res.summary
                        }
                    } else {
                        val errText = res?.summary?.takeIf { it.isNotBlank() }
                            ?: "No se pudo completar el giro en Firebase."
                        statusByBanner = statusByBanner + (activeBannerId to errText)
                        errorByBanner = errorByBanner + (activeBannerId to true)
                        highlightedPrizeId = null
                    }
                    spinInFlight = false
                    spinGuard.release(guardKey)
                }
            }
        } else {
            scope.launch {
                val drawCount = count.coerceAtMost(snapshotPool.size)
                val drawn = snapshotPool.shuffled(Random(System.nanoTime())).take(drawCount)
                val targetId = drawn.last().id
                runWheelHighlightAnimation(snapshotPool.map { it.id }, targetId) { activeId ->
                    highlightedPrizeId = activeId
                }
                val updated = (wonByBanner[activeBannerId] ?: baseWonAtSpinStart) + drawn.map { it.id }
                wonByBanner = wonByBanner + (activeBannerId to updated)
                val summary = if (drawn.size == 1) {
                    "¡Ganaste: ${drawn.first().label}!"
                } else {
                    "¡Ganaste (${drawn.size}): ${drawn.joinToString(", ") { it.label }}!"
                }
                statusByBanner = statusByBanner + (activeBannerId to summary)
                errorByBanner = errorByBanner + (activeBannerId to false)
                highlightedPrizeId = targetId
                wonPopupData = drawn to summary
                spinInFlight = false
                spinGuard.release(guardKey)
            }
        }
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // === IZQUIERDA: Banners con imagen CyberClub ===
            Column(
                modifier = Modifier
                    .width(154.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF141122), Color(0xFF0C0A15))
                        )
                    )
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(14.dp))
                    Text(
                        text = "RULETAS CYBERCLUB",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp,
                        color = NeonCyan
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    safeBanners.forEach { b ->
                        val active = b.id == banner.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) CtaYellowClean else MatteBorderSubtle,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = !spinInFlight) {
                                    selectedBannerId = b.id
                                    highlightedPrizeId = null
                                }
                                .testTag("royale_banner_${b.id}")
                        ) {
                            RoyaleArtwork(
                                resId = b.bannerResId,
                                isVectorArt = false,
                                contentDescription = b.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (active) 0.86f else 0.50f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            0f to VoidBlack.copy(alpha = 0.90f),
                                            0.65f to VoidBlack.copy(alpha = 0.55f),
                                            1f to Color.Transparent
                                        )
                                    )
                            )
                            // Acento lateral activo
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(CtaYellowClean)
                                        .align(Alignment.CenterStart)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = b.title,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (active) CtaYellowClean else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = b.subtitle,
                                        fontSize = 7.5.sp,
                                        color = Color(0xFFD6DCE8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(VoidBlack.copy(alpha = 0.78f))
                                        .border(1.dp, if (active) NeonCyan.copy(alpha = 0.65f) else MatteBorderSubtle, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Diamond, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(9.dp))
                                    Text(
                                        text = "${b.spinCostDiamonds}",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // === CENTRO: Cuadrícula 3x3 de premios con imagen/rareza y CONFIRMAR en el centro ===
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF141124), Color(0xFF0B0914))
                        )
                    )
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = banner.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                spinInFlight -> "Girando ruleta..."
                                !statusText.isNullOrBlank() -> statusText
                                !exclusionsLocked -> "Paso 1: toca 2 premios para eliminar (${excludedDraft.size}/2) y confirma en el centro"
                                remainingPool.isEmpty() -> "Tablero completado · Pulsa REINICIAR en el centro"
                                else -> "Paso 2: gira · ${remainingPool.size}/${(banner.prizes.size - confirmedExcluded.size).coerceAtLeast(1)} premios activos"
                            },
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                spinInFlight -> CtaYellowClean
                                isErrorStatus -> Color(0xFFF87171)
                                !statusText.isNullOrBlank() && "Ganaste" in statusText -> HoloGreen
                                !exclusionsLocked -> AccentPurpleA855
                                else -> TextSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (banner.supportsExclusion && exclusionsLocked && boardWonIds.isEmpty() && remainingPool.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
                                    .clickable(enabled = !spinInFlight) { editExclusions() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("royale_edit_exclusions_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("CAMBIAR", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                            }
                        }

                        // Botón "?" de probabilidades (target mínimo 48.dp)
                        IconButton(
                            onClick = { showProbabilityDialog = true },
                            modifier = Modifier.testTag("royale_probability_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MatteSurfaceSolid)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Ver probabilidades de premios",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (isErrorStatus && !statusText.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF2B1117))
                            .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("royale_error_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = statusText,
                            color = Color(0xFFFECACA),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val hasCoinConversions = remember(banner.prizes) {
                    banner.prizes.any { RoyaleRewardCatalog.conversionLabel(it.id) != null }
                }
                if (hasCoinConversions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF1D182F))
                            .border(1.dp, CtaYellowClean.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("royale_conversion_notice"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CtaYellowClean,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Aviso: Cajas y Tokens no existen en Inventario y se entregan al instante en Monedas reales.",
                            color = Color(0xFFFDE68A),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (banner.prizes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Pool de premios vacío. Intenta más tarde.", fontSize = 11.sp, color = TextSecondary)
                    }
                } else {
                    // Distribución 3x3:
                    // Fila 0: premios 0, 1, 2
                    // Fila 1: premio 7, BOTÓN CONFIRMAR/HUB EN EL MEDIO, premio 3
                    // Fila 2: premios 6, 5, 4 (en sentido horario para animar como ruleta)
                    val slotOrder: List<Int?> = listOf(
                        0, 1, 2,
                        7, null, 3,
                        6, 5, 4
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (rowIdx in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (colIdx in 0 until 3) {
                                    val prizeIndex = slotOrder[rowIdx * 3 + colIdx]
                                    if (prizeIndex == null) {
                                        // CELDA CENTRAL: CONFIRMAR / REINICIAR / NÚCLEO RULETA
                                        RoyaleCenterActionTile(
                                            banner = banner,
                                            exclusionsLocked = exclusionsLocked,
                                            excludedDraftCount = excludedDraft.size,
                                            remainingCount = remainingPool.size,
                                            spinInFlight = spinInFlight,
                                            onConfirmExclusions = ::confirmExclusions,
                                            onResetBoard = ::resetBannerBoard,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    } else {
                                        val prize = banner.prizes.getOrNull(prizeIndex)
                                        if (prize != null) {
                                            val isExcluded = prize.id in confirmedExcluded || (!exclusionsLocked && prize.id in excludedDraft)
                                            val isWon = prize.id in wonPrizeIds
                                            val isHighlighted = prize.id == highlightedPrizeId
                                            val canToggleExclude = !spinInFlight && !exclusionsLocked && !prize.isGrandPrize && !isWon

                                            RoyaleGridPrizeTile(
                                                prize = prize,
                                                isExcluded = isExcluded,
                                                isWon = isWon,
                                                isHighlighted = isHighlighted,
                                                isSpinning = spinInFlight,
                                                canToggleExclude = canToggleExclude,
                                                onClick = {
                                                    val next = if (prize.id in excludedDraft) {
                                                        excludedDraft - prize.id
                                                    } else if (excludedDraft.size < 2) {
                                                        excludedDraft + prize.id
                                                    } else {
                                                        excludedDraft
                                                    }
                                                    excludedDraftByBanner = excludedDraftByBanner + (banner.id to next)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === DERECHA: Premio mayor grande girando + atributos + botones 1 GIRO / 5 GIROS ===
            Column(
                modifier = Modifier
                    .width(226.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF17132A), Color(0xFF0C0A15))
                        )
                    )
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Premio mayor animado y girando
                RoyaleRotatingGrandPrizeCard(
                    banner = banner,
                    isSpinning = spinInFlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.12f)
                )

                // Atributos del premio destacado
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.88f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MatteSurfaceSolid)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "ATRIBUTOS",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        color = AccentPurpleA855
                    )
                    banner.attributes.forEach { attr ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(attr.label, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                Text("${attr.value}", fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                            }
                            LinearProgressIndicator(
                                progress = { (attr.value / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = AccentPurpleA855,
                                trackColor = VoidBlack
                            )
                        }
                    }
                }

                // Botones de giro (mismos precios y callbacks exactos)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { triggerSpin(1) },
                        enabled = !spinInFlight && remainingPool.isNotEmpty(),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = TextPrimary),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(
                                width = 1.dp,
                                color = if (exclusionsLocked) AccentPurpleA855 else MatteBorderSubtle,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .testTag("royale_spin_1_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("1 GIRO", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Default.Diamond, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(10.dp))
                                Text("${banner.spinCostDiamonds}", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                            }
                        }
                    }

                    Button(
                        onClick = { triggerSpin(5) },
                        enabled = !spinInFlight && remainingPool.isNotEmpty(),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (exclusionsLocked) CtaYellowClean else MatteSurfaceSolid,
                            contentColor = if (exclusionsLocked) VoidBlack else TextSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("royale_spin_5_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("5 GIROS", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Default.Diamond,
                                    contentDescription = null,
                                    tint = if (exclusionsLocked) VoidBlack else TextSecondary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text("${banner.fiveSpinCostDiamonds}", fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }

        // Ventana emergente de probabilidades ("?")
        if (showProbabilityDialog) {
            RoyaleProbabilityDialog(
                banner = banner,
                confirmedExcluded = confirmedExcluded,
                wonPrizeIds = wonPrizeIds,
                onDismiss = { showProbabilityDialog = false }
            )
        }

        // Ventana emergente del premio ganado tras girar
        val popup = wonPopupData
        if (popup != null) {
            RoyalePrizePopupDialog(
                prizes = popup.first,
                summary = popup.second,
                onDismiss = { wonPopupData = null }
            )
        }
    }
}

@Composable
private fun RoyaleCenterActionTile(
    banner: RoyaleBanner,
    exclusionsLocked: Boolean,
    excludedDraftCount: Int,
    remainingCount: Int,
    spinInFlight: Boolean,
    onConfirmExclusions: () -> Unit,
    onResetBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        remainingCount == 0 && banner.prizes.isNotEmpty() -> {
            Column(
                modifier = modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(CtaYellowClean, Color(0xFFD97706))
                        )
                    )
                    .border(1.5.dp, Color(0xFFFEF08A), RoundedCornerShape(9.dp))
                    .clickable(enabled = !spinInFlight, onClick = onResetBoard)
                    .padding(6.dp)
                    .testTag("royale_reset_btn"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reiniciar tablero", tint = VoidBlack, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(2.dp))
                Text("REINICIAR", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = VoidBlack)
                Text("TABLERO", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = VoidBlack.copy(alpha = 0.8f))
            }
        }

        !exclusionsLocked -> {
            val ready = excludedDraftCount == 2
            Column(
                modifier = modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (ready) {
                            Brush.radialGradient(listOf(CtaYellowClean, Color(0xFFEAB308)))
                        } else {
                            Brush.radialGradient(listOf(Color(0xFF282040), Color(0xFF171326)))
                        }
                    )
                    .border(
                        width = if (ready) 1.5.dp else 1.dp,
                        color = if (ready) Color(0xFFFEF08A) else AccentPurpleA855.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(enabled = ready && !spinInFlight, onClick = onConfirmExclusions)
                    .padding(6.dp)
                    .testTag("royale_confirm_exclusions_btn"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Confirmar premios eliminados",
                    tint = if (ready) VoidBlack else AccentPurpleA855,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "CONFIRMAR",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (ready) VoidBlack else TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ELIMINAR $excludedDraftCount/2",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ready) VoidBlack.copy(alpha = 0.82f) else TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        else -> {
            val pulse = rememberInfiniteTransition(label = "center_core_pulse")
            val glowAlpha by pulse.animateFloat(
                initialValue = 0.45f,
                targetValue = 0.95f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "core_alpha"
            )
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(
                                if (spinInFlight) Color(0xFF3E2D0F) else Color(0xFF1D1836),
                                VoidBlack
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = (if (spinInFlight) CtaYellowClean else NeonCyan).copy(alpha = glowAlpha),
                        shape = RoundedCornerShape(9.dp)
                    )
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (spinInFlight) Icons.Default.AutoAwesome else Icons.Default.Casino,
                    contentDescription = null,
                    tint = if (spinInFlight) CtaYellowClean else NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (spinInFlight) "GIRANDO" else "CYBERCLUB",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                    color = if (spinInFlight) CtaYellowClean else TextPrimary
                )
                Text(
                    text = if (spinInFlight) "SUERTE..." else "$remainingCount RESTANTES",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun RoyaleGridPrizeTile(
    prize: RoyalePrize,
    isExcluded: Boolean,
    isWon: Boolean,
    isHighlighted: Boolean,
    isSpinning: Boolean,
    canToggleExclude: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rarityColor = Color(prize.rarityColorHex)
    val borderCol by animateColorAsState(
        targetValue = when {
            isHighlighted -> CtaYellowClean
            isWon -> HoloGreen
            isExcluded -> Color(0xFFEF4444)
            else -> rarityColor.copy(alpha = if (prize.isGrandPrize) 0.95f else 0.55f)
        },
        animationSpec = tween(durationMillis = 100),
        label = "prize_border"
    )
    val cellScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "prize_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = cellScale
                scaleY = cellScale
            }
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    when {
                        isHighlighted -> listOf(Color(0xFF42320E), Color(0xFF1D1607))
                        isWon -> listOf(Color(0xFF0F2D1D), Color(0xFF091610))
                        isExcluded -> listOf(Color(0xFF281218), Color(0xFF120A0D))
                        else -> listOf(rarityColor.copy(alpha = 0.22f), Color(0xFF12101E))
                    }
                )
            )
            .border(if (isHighlighted) 2.dp else 1.2.dp, borderCol, RoundedCornerShape(8.dp))
            .alpha(if (isExcluded) 0.52f else 1f)
            .clickable(enabled = canToggleExclude, onClick = onClick)
            .padding(5.dp)
            .testTag("royale_prize_${prize.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prize.rarityLabel,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isHighlighted) CtaYellowClean else rarityColor,
                    maxLines = 1
                )
                when {
                    isWon -> Icon(Icons.Default.CheckCircle, contentDescription = "Obtenido", tint = HoloGreen, modifier = Modifier.size(12.dp))
                    isExcluded -> Icon(Icons.Default.Block, contentDescription = "Eliminado", tint = Color(0xFFEF4444), modifier = Modifier.size(12.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(rarityColor.copy(alpha = 0.14f))
                        .border(0.7.dp, rarityColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    RoyaleArtwork(
                        resId = prize.imageResId,
                        isVectorArt = prize.isVectorArt,
                        contentDescription = prize.label,
                        contentScale = if (prize.isVectorArt) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (prize.isVectorArt) 4.dp else 0.dp)
                    )
                }
            }

            val conversionTag = RoyaleRewardCatalog.conversionLabel(prize.id)
            Text(
                text = prize.label,
                fontSize = 7.8.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Text(
                text = when {
                    isHighlighted && isSpinning -> "● SELECCIÓN"
                    isWon -> "OBTENIDO"
                    isExcluded -> "ELIMINADO"
                    prize.isGrandPrize -> "PREMIO MAYOR"
                    canToggleExclude -> conversionTag?.let { "ELIMINAR · $it" } ?: "TOCA ELIMINAR"
                    conversionTag != null -> conversionTag
                    else -> "DISPONIBLE"
                },
                fontSize = 5.8.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    isHighlighted -> CtaYellowClean
                    isWon -> HoloGreen
                    isExcluded -> Color(0xFFF87171)
                    prize.isGrandPrize -> CtaYellowClean
                    conversionTag != null -> Color(0xFFFDE68A)
                    else -> TextSecondary
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RoyaleRotatingGrandPrizeCard(
    banner: RoyaleBanner,
    isSpinning: Boolean,
    modifier: Modifier = Modifier
) {
    val grandPrize = remember(banner) { banner.prizes.firstOrNull { it.isGrandPrize } ?: banner.prizes.firstOrNull() }
    val accent = Color(grandPrize?.rarityColorHex ?: 0xFFFACC15)

    val infiniteTransition = rememberInfiniteTransition(label = "grand_prize_turn")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpinning) 1200 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rot"
    )
    val phaseAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "turntable_phase"
    )
    val yawDegrees = sin(phaseAngle) * 18f
    val floatOffsetY = sin(phaseAngle * 2f) * 3.5f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.24f), Color(0xFF0E0B18))
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        // Halo orbital giratorio de fondo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (minOf(size.width, size.height) * 0.42f)
            val center = Offset(size.width / 2f, size.height * 0.48f)
            drawCircle(
                color = accent.copy(alpha = 0.16f),
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent, NeonCyan, AccentPurpleA855, accent)),
                startAngle = ringRotation,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PREMIO MAYOR",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidBlack.copy(alpha = 0.75f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
                Text(
                    text = grandPrize?.rarityLabel ?: "MÍTICO",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    color = VoidBlack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                RoyaleArtwork(
                    resId = banner.featuredResId,
                    isVectorArt = false,
                    contentDescription = banner.featuredName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            rotationY = yawDegrees
                            translationY = floatOffsetY
                            cameraDistance = 10f * density
                        }
                        .clip(CircleShape)
                        .border(1.5.dp, accent.copy(alpha = 0.85f), CircleShape)
                )
            }

            Text(
                text = banner.featuredName,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoyaleProbabilityDialog(
    banner: RoyaleBanner,
    confirmedExcluded: Set<String>,
    wonPrizeIds: Set<String>,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val activePrizes = remember(banner.prizes, confirmedExcluded, wonPrizeIds) {
        banner.prizes.filter { it.id !in confirmedExcluded && it.id !in wonPrizeIds }
    }
    val activeWeightTotal = remember(activePrizes) {
        activePrizes.sumOf { prizeDropWeight(it) }.coerceAtLeast(1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(80f)
            .background(VoidBlack.copy(alpha = 0.80f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(18.dp)
            .testTag("royale_probability_modal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MatteSurfaceDark)
                .border(1.2.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PROBABILIDADES · ${banner.title}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan
                    )
                    Text(
                        text = "Tasas calculadas sobre los premios disponibles en el tablero",
                        fontSize = 8.5.sp,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar probabilidades", tint = TextPrimary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                banner.prizes.forEach { prize ->
                    val rarityColor = Color(prize.rarityColorHex)
                    val isExcluded = prize.id in confirmedExcluded
                    val isWon = prize.id in wonPrizeIds
                    val pctText = when {
                        isExcluded -> "Eliminado"
                        isWon -> "Obtenido"
                        else -> {
                            val pct = (prizeDropWeight(prize).toDouble() / activeWeightTotal.toDouble()) * 100.0
                            String.format(Locale.US, "%.1f%%", pct)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(MatteSurfaceSolid)
                            .border(1.dp, rarityColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyaleArtwork(
                            resId = prize.imageResId,
                            isVectorArt = prize.isVectorArt,
                            contentDescription = prize.label,
                            contentScale = if (prize.isVectorArt) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(rarityColor.copy(alpha = 0.14f))
                        )
                        val convBadge = RoyaleRewardCatalog.conversionLabel(prize.id)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (convBadge != null) "${prize.label} ($convBadge)" else prize.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(prize.rarityLabel, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = rarityColor)
                        }
                        Text(
                            text = pctText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = when {
                                isWon -> HoloGreen
                                isExcluded -> Color(0xFFF87171)
                                else -> CtaYellowClean
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(7.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("ENTENDIDO", fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun RoyalePrizePopupDialog(
    prizes: List<RoyalePrize>,
    summary: String,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val topPrize = remember(prizes) {
        prizes.maxByOrNull { if (it.isGrandPrize) 1000 else (100 - prizeDropWeight(it)) } ?: prizes.first()
    }
    val highlightColor = Color(topPrize.rarityColorHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(90f)
            .background(VoidBlack.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(18.dp)
            .testTag("royale_prize_popup"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(highlightColor.copy(alpha = 0.24f), Color(0xFF120F1F))
                    )
                )
                .border(1.8.dp, highlightColor, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = highlightColor, modifier = Modifier.size(18.dp))
                Text(
                    text = if (prizes.size == 1) "¡PREMIO OBTENIDO!" else "¡PREMIOS OBTENIDOS (${prizes.size})!",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = highlightColor
                )
            }

            if (prizes.size == 1) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(highlightColor.copy(alpha = 0.16f))
                        .border(1.5.dp, highlightColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    RoyaleArtwork(
                        resId = topPrize.imageResId,
                        isVectorArt = topPrize.isVectorArt,
                        contentDescription = topPrize.label,
                        contentScale = if (topPrize.isVectorArt) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (topPrize.isVectorArt) 12.dp else 0.dp)
                    )
                }
                Text(
                    text = topPrize.rarityLabel,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    color = VoidBlack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(highlightColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
                val singleConv = RoyaleRewardCatalog.conversionLabel(topPrize.id)
                Text(
                    text = if (singleConv != null) "${topPrize.label} ($singleConv)" else topPrize.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prizes.take(5).forEach { prize ->
                        val pColor = Color(prize.rarityColorHex)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MatteSurfaceSolid)
                                .border(1.dp, pColor, RoundedCornerShape(8.dp))
                                .padding(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RoyaleArtwork(
                                resId = prize.imageResId,
                                isVectorArt = prize.isVectorArt,
                                contentDescription = prize.label,
                                contentScale = if (prize.isVectorArt) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            val convBadge = RoyaleRewardCatalog.conversionLabel(prize.id)
                            Text(
                                text = if (convBadge != null) "${prize.label}\n($convBadge)" else prize.label,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = summary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("ACEPTAR", fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

private suspend fun runWheelHighlightAnimation(
    poolIds: List<String>,
    targetId: String,
    onHighlight: (String?) -> Unit
) {
    if (poolIds.isEmpty()) return
    if (poolIds.size == 1) {
        onHighlight(poolIds.first())
        delay(240)
        return
    }
    val totalSteps = (poolIds.size * 2 + 5).coerceIn(12, 20)
    val startIdx = poolIds.indexOf(targetId).let { if (it < 0) 0 else it }
    for (step in 0 until totalSteps) {
        val id = if (step == totalSteps - 1) {
            targetId
        } else {
            poolIds[(startIdx + step) % poolIds.size]
        }
        onHighlight(id)
        val delayMs = when {
            step > totalSteps - 3 -> 210L
            step > totalSteps - 6 -> 130L
            else -> 64L
        }
        delay(delayMs)
    }
}

/**
 * Superposición modal de Luck Royale con z-index superior al canvas 3D solo cuando está abierta.
 */
@Composable
fun LuckRoyaleOverlayModal(
    diamondsBalance: Long,
    ownedIds: Set<String> = emptySet(),
    savedWonIds: Set<String> = emptySet(),
    savedExcludedByBanner: Map<String, List<String>> = emptyMap(),
    banners: List<RoyaleBanner> = DEFAULT_ROYALE_BANNERS,
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onSaveExclusions: ((bannerId: String, excludedIds: List<String>, onDone: (String?) -> Unit) -> Unit)? = null,
    onResetBanner: ((bannerId: String, onDone: (String?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(Color(0xFF0A0812))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("lobby_luck_royale_modal")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MatteSurfaceDark)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(18.dp))
                    Text("LUCK ROYALE", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = TextPrimary)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(MatteSurfaceSolid)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Diamond, contentDescription = "Gemas", tint = NeonCyan, modifier = Modifier.size(13.dp))
                        Text("$diamondsBalance", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("luck_royale_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar Luck Royale", tint = TextPrimary)
                    }
                }
            }

            LuckRoyaleView(
                banners = banners,
                diamondsBalance = diamondsBalance,
                ownedIds = ownedIds,
                savedWonIds = savedWonIds,
                savedExcludedByBanner = savedExcludedByBanner,
                onSpinRoyale = onSpinRoyale,
                onSaveExclusions = onSaveExclusions,
                onResetBanner = onResetBanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}
