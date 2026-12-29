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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.random.Random

data class RoyalePrize(
    val id: String,
    val label: String,
    val rarityLabel: String,
    val rarityColorHex: Long,
    val isGrandPrize: Boolean = false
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
    val prizes: List<RoyalePrize>
)

data class RoyaleSpinResult(
    val bannerId: String,
    val prizeIds: List<String>,
    val summary: String
)

val DEFAULT_ROYALE_BANNERS: List<RoyaleBanner> = listOf(
    RoyaleBanner(
        id = "royale_magic_aegis",
        title = "RULETA MÁGICA",
        subtitle = "Elimina 2 premios y gira",
        spinCostDiamonds = 19L,
        fiveSpinCostDiamonds = 79L,
        supportsExclusion = true,
        bannerResId = R.drawable.img_season7_banner_1798520451688,
        featuredName = "Rifle Égida de Plata",
        attributes = listOf(
            RoyaleAttribute("DAÑO", 86),
            RoyaleAttribute("CADENCIA", 74),
            RoyaleAttribute("RANGO", 82),
            RoyaleAttribute("ESTABILIDAD", 79)
        ),
        prizes = listOf(
            RoyalePrize("rp_aegis_rifle", "Rifle Égida", "MÍTICO", 0xFFFACC15, isGrandPrize = true),
            RoyalePrize("rp_nova_wing", "Ala Nova", "LEGENDARIO", 0xFFA855F7),
            RoyalePrize("rp_crate_elite", "Caja Élite", "ÉPICO", 0xFF00E5FF),
            RoyalePrize("rp_pack_react", "Mochila Reactor", "ÉPICO", 0xFFA855F7),
            RoyalePrize("rp_emote_win", "Emote Victoria", "RARO", 0xFF60A5FA),
            RoyalePrize("rp_coins_500", "500 Monedas", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_tokens_15", "15 Tokens", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_gems_20", "20 Gemas", "RARO", 0xFF00E5FF)
        )
    ),
    RoyaleBanner(
        id = "royale_evo_arms",
        title = "ARMA EVOLUTIVA",
        subtitle = "Aspecto legendario NV.1–7",
        spinCostDiamonds = 29L,
        fiveSpinCostDiamonds = 129L,
        supportsExclusion = false,
        bannerResId = R.drawable.img_event_cyber_banner_1798149495750,
        featuredName = "SMG Eclipse Carmesí",
        attributes = listOf(
            RoyaleAttribute("DAÑO", 78),
            RoyaleAttribute("CADENCIA", 94),
            RoyaleAttribute("RANGO", 68),
            RoyaleAttribute("ESTABILIDAD", 84)
        ),
        prizes = listOf(
            RoyalePrize("rp_eclipse_smg", "SMG Eclipse", "MÍTICO", 0xFFFACC15, isGrandPrize = true),
            RoyalePrize("rp_token_evo_5", "5 Token Evo", "LEGENDARIO", 0xFFA855F7),
            RoyalePrize("rp_crate_evo", "Caja Evolutiva", "ÉPICO", 0xFF00E5FF),
            RoyalePrize("rp_visor_cyber", "Visor Cyber", "RARO", 0xFF60A5FA),
            RoyalePrize("rp_coins_800", "800 Monedas", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_tokens_25", "25 Tokens", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_gems_35", "35 Gemas", "RARO", 0xFF00E5FF),
            RoyalePrize("rp_frame_evo", "Marco Eclipse", "ÉPICO", 0xFFA855F7)
        )
    ),
    RoyaleBanner(
        id = "royale_elite_agents",
        title = "AGENTES ÉLITE",
        subtitle = "Aspectos tácticos limitados",
        spinCostDiamonds = 25L,
        fiveSpinCostDiamonds = 109L,
        supportsExclusion = true,
        bannerResId = R.drawable.img_login_moon_city_1798520452283,
        featuredName = "Pack Operador Noctis",
        attributes = listOf(
            RoyaleAttribute("RAREZA", 95),
            RoyaleAttribute("SIGILO", 88),
            RoyaleAttribute("MOVILIDAD", 81),
            RoyaleAttribute("ESTILO", 92)
        ),
        prizes = listOf(
            RoyalePrize("rp_noctis_pack", "Pack Noctis", "MÍTICO", 0xFFFACC15, isGrandPrize = true),
            RoyalePrize("rp_pet_shadow", "Mascota Sombra", "LEGENDARIO", 0xFFA855F7),
            RoyalePrize("rp_crate_agent", "Caja Agente", "ÉPICO", 0xFF00E5FF),
            RoyalePrize("rp_emote_bow", "Emote Ninja", "RARO", 0xFF60A5FA),
            RoyalePrize("rp_banner_moon", "Banner Lunar", "RARO", 0xFF60A5FA),
            RoyalePrize("rp_coins_600", "600 Monedas", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_tokens_20", "20 Tokens", "COMÚN", 0xFF94A3B8),
            RoyalePrize("rp_gems_25", "25 Gemas", "RARO", 0xFF00E5FF)
        )
    )
)

@Composable
fun LuckRoyaleView(
    banners: List<RoyaleBanner> = DEFAULT_ROYALE_BANNERS,
    diamondsBalance: Long = 0L,
    ownedIds: Set<String> = emptySet(),
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)

    // Safe fallback contract: { pools: [], ownedIds: [] }
    val safeBanners = remember(banners) { banners }
    if (safeBanners.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MatteSurfaceDark)
                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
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

    var selectedBannerId by remember(safeBanners) { mutableStateOf(safeBanners.first().id) }
    val banner = remember(safeBanners, selectedBannerId) {
        safeBanners.firstOrNull { it.id == selectedBannerId } ?: safeBanners.first()
    }

    // Track per-banner excluded (max 2) and won prizes (no-repeat board), seeded with ownedIds
    var excludedDraft by remember(banner.id) { mutableStateOf(emptySet<String>()) }
    var confirmedExcluded by remember(banner.id) { mutableStateOf(emptySet<String>()) }
    var wonPrizeIds by remember(banner.id, ownedIds) { mutableStateOf(ownedIds) }
    var spinInFlight by remember { mutableStateOf(false) }
    var lastResultText by remember(banner.id) { mutableStateOf<String?>(null) }
    val spinGuard = remember(banner.id) { ActionGuard() }

    val exclusionsLocked = !banner.supportsExclusion || confirmedExcluded.size == 2
    val remainingPool = remember(banner.prizes, confirmedExcluded, wonPrizeIds) {
        banner.prizes.filter { it.id !in confirmedExcluded && it.id !in wonPrizeIds }
    }

    fun triggerSpin(count: Int) {
        if (spinInFlight) return
        if (!exclusionsLocked) {
            lastResultText = "Selecciona 2 ítems para eliminar y pulsa CONFIRMAR."
            return
        }
        if (remainingPool.isEmpty()) {
            lastResultText = "Ya obtuviste todos los premios de este tablero."
            return
        }
        val cost = if (count >= 5) banner.fiveSpinCostDiamonds else banner.spinCostDiamonds
        if (diamondsBalance < cost && onSpinRoyale != null) {
            lastResultText = "Necesitas $cost Gemas para girar."
            return
        }
        val guardKey = "spin_${banner.id}_$count"
        if (!spinGuard.tryAcquire(guardKey)) return
        spinInFlight = true
        if (onSpinRoyale != null) {
            onSpinRoyale(banner.id, count, confirmedExcluded.toList()) { res ->
                spinGuard.release(guardKey)
                spinInFlight = false
                if (res != null) {
                    wonPrizeIds = wonPrizeIds + res.prizeIds
                    lastResultText = res.summary
                } else {
                    lastResultText = "Giro no disponible en este momento."
                }
            }
        } else {
            val drawCount = count.coerceAtMost(remainingPool.size)
            val drawn = remainingPool.shuffled(Random(System.currentTimeMillis())).take(drawCount)
            wonPrizeIds = wonPrizeIds + drawn.map { it.id }
            lastResultText = "¡Obtenido: ${drawn.joinToString(", ") { it.label }}!"
            spinInFlight = false
            spinGuard.release(guardKey)
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // === Selector lateral de banners ===
        Column(
            modifier = Modifier
                .width(146.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(MatteSurfaceDark)
                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(14.dp))
                Text("BANNERS", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = TextSecondary)
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                safeBanners.forEach { b ->
                    val active = b.id == banner.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MatteSurfaceSolid else VoidBlack.copy(alpha = 0.55f))
                            .border(1.dp, if (active) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { selectedBannerId = b.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(46.dp)
                                .background(if (active) AccentPurpleA855 else Color.Transparent)
                        )
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(b.title, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (active) TextPrimary else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(b.subtitle, fontSize = 7.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // === Tablero central de premios sin repetir (eliminar 2 ítems + CONFIRMAR) ===
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(MatteSurfaceDark)
                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(banner.title, fontSize = 12.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                    Text(
                        text = when {
                            !exclusionsLocked -> "Toca 2 premios para eliminar (${excludedDraft.size}/2)"
                            !lastResultText.isNullOrBlank() -> lastResultText!!
                            else -> "Premios restantes: ${remainingPool.size}/${banner.prizes.size - confirmedExcluded.size} · Sin repetir"
                        },
                        fontSize = 9.sp,
                        color = if (!lastResultText.isNullOrBlank()) HoloGreen else AccentPurpleA855,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!exclusionsLocked) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (excludedDraft.size == 2) CtaYellowClean else MatteSurfaceSolid)
                            .border(1.dp, if (excludedDraft.size == 2) CtaYellowClean else MatteBorderSubtle, RoundedCornerShape(5.dp))
                            .clickable(enabled = excludedDraft.size == 2) {
                                confirmedExcluded = excludedDraft
                                lastResultText = "2 ítems eliminados. ¡Listo para girar!"
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("royale_confirm_exclusions_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "CONFIRMAR",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (excludedDraft.size == 2) VoidBlack else TextSecondary
                        )
                    }
                }
            }

            if (banner.prizes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Pool de premios vacío. Intenta más tarde.", fontSize = 11.sp, color = TextSecondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(banner.prizes, key = { it.id }) { prize ->
                        val isExcluded = prize.id in confirmedExcluded || (!exclusionsLocked && prize.id in excludedDraft)
                        val isWon = prize.id in wonPrizeIds
                        val canToggleExclude = !exclusionsLocked && !prize.isGrandPrize && !isWon

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    when {
                                        isWon -> Color(0xFF0E1D15)
                                        isExcluded -> Color(0xFF1F1218)
                                        prize.isGrandPrize -> Color(0xFF1F1A12)
                                        else -> MatteSurfaceSolid
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isWon -> HoloGreen
                                        isExcluded -> Color(0xFFEF4444)
                                        prize.isGrandPrize -> CtaYellowClean
                                        else -> MatteBorderSubtle
                                    },
                                    RoundedCornerShape(7.dp)
                                )
                                .alpha(if (isExcluded) 0.58f else 1f)
                                .clickable(enabled = canToggleExclude) {
                                    excludedDraft = if (prize.id in excludedDraft) {
                                        excludedDraft - prize.id
                                    } else if (excludedDraft.size < 2) {
                                        excludedDraft + prize.id
                                    } else {
                                        excludedDraft
                                    }
                                }
                                .padding(6.dp)
                                .testTag("royale_prize_${prize.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(prize.rarityLabel, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(prize.rarityColorHex))
                                when {
                                    isWon -> Icon(Icons.Default.CheckCircle, contentDescription = "Obtenido", tint = HoloGreen, modifier = Modifier.size(12.dp))
                                    isExcluded -> Icon(Icons.Default.Block, contentDescription = "Eliminado", tint = Color(0xFFEF4444), modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = prize.label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when {
                                    isWon -> "OBTENIDO"
                                    isExcluded -> "ELIMINADO"
                                    prize.isGrandPrize -> "PREMIO MAYOR"
                                    canToggleExclude -> "TOCA ELIMINAR"
                                    else -> "DISPONIBLE"
                                },
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isWon -> HoloGreen
                                    isExcluded -> Color(0xFFEF4444)
                                    prize.isGrandPrize -> CtaYellowClean
                                    else -> TextSecondary
                                }
                            )
                        }
                    }
                }
            }
        }

        // === Panel derecho: premio destacado, atributos y botones 1 GIRO / 5 GIROS ===
        Column(
            modifier = Modifier
                .width(214.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(MatteSurfaceDark)
                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(1.dp, AccentPurple9333, RoundedCornerShape(7.dp))
            ) {
                Image(
                    painter = painterResource(id = banner.bannerResId),
                    contentDescription = banner.featuredName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.25f to Color.Transparent, 1f to VoidBlack.copy(alpha = 0.88f)))
                )
                Text(
                    text = banner.featuredName,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(7.dp)
                )
            }

            // Tabla de atributos del premio destacado
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MatteSurfaceSolid)
                    .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("ATRIBUTOS", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = AccentPurpleA855)
                banner.attributes.forEach { attr ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(attr.label, fontSize = 8.sp, color = TextSecondary)
                            Text("${attr.value}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        LinearProgressIndicator(
                            progress = { (attr.value / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = AccentPurpleA855,
                            trackColor = VoidBlack
                        )
                    }
                }
            }

            // Botones 1 GIRO y 5 GIROS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { triggerSpin(1) },
                    enabled = !spinInFlight && remainingPool.isNotEmpty(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MatteSurfaceSolid, contentColor = TextPrimary),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, AccentPurpleA855, RoundedCornerShape(6.dp))
                        .testTag("royale_spin_1_btn")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("1 GIRO", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(10.dp))
                            Text("${banner.spinCostDiamonds}", fontSize = 8.5.sp, color = NeonCyan)
                        }
                    }
                }

                Button(
                    onClick = { triggerSpin(5) },
                    enabled = !spinInFlight && remainingPool.isNotEmpty(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("royale_spin_5_btn")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("5 GIROS", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = VoidBlack, modifier = Modifier.size(10.dp))
                            Text("${banner.fiveSpinCostDiamonds}", fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Superposición modal de Luck Royale con z-index superior al canvas 3D solo cuando está abierta.
 */
@Composable
fun LuckRoyaleOverlayModal(
    diamondsBalance: Long,
    ownedIds: Set<String> = emptySet(),
    banners: List<RoyaleBanner> = DEFAULT_ROYALE_BANNERS,
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(VoidBlack.copy(alpha = 0.9f))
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
                    .height(42.dp)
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
                onSpinRoyale = onSpinRoyale,
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }
}

