package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AchievementCategory
import com.example.data.model.AchievementDef
import com.example.data.model.BattlePassTier
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerDirectoryEntry
import com.example.data.model.RankTier
import com.example.data.model.UserProfile
import com.example.ui.components.BadgeRow
import com.example.ui.components.CurrencyPill
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold

@Composable
fun BattlePassScreen(
    profile: UserProfile?,
    onUnlockPremium: ((String) -> Unit) -> Unit,
    onClaimTier: (BattlePassTier, Boolean, (String) -> Unit) -> Unit,
    onClaimAchievement: (AchievementDef, (String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    var achCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val safeProfile = profile ?: UserProfile()
    val passState = remember(profile) { resolveBattlePassState(profile) }
    val claimedAch = profile?.claimedAchievements ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        if (tab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabChip("PASE (50 NIVELES)", true, WarmGold) { tab = 0 }
                TabChip("LOGROS Y RACHA", false, ElectricViolet) { tab = 1 }
                Spacer(Modifier.weight(1f))
                CurrencyPill(false, profile?.coins ?: 0L)
                CurrencyPill(true, profile?.diamonds ?: 0L)
            }
            CyberBattlePassContent(
                state = passState,
                showCloseButton = true,
                feedbackMessage = feedback,
                onUpgradePremium = { onUnlockPremium { feedback = it } },
                onClaimReward = { level, track ->
                    val tier = buildBattlePassTierForLevel(level)
                    onClaimTier(tier, track == PassTrack.PREMIUM) { feedback = it }
                },
                onDismiss = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF141122))
                    .border(1.dp, Color(0xFF3B1D5E), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = TextPrimary) }
                    Icon(Icons.Default.MilitaryTech, null, tint = WarmGold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("LOGROS Y RACHA", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = TextPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyPill(false, profile?.coins ?: 0L)
                    CurrencyPill(true, profile?.diamonds ?: 0L)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                TabChip("PASE (50 NIVELES)", false, WarmGold) { tab = 0 }
                TabChip("LOGROS Y RACHA", true, ElectricViolet) { tab = 1 }
            }
            if (feedback != null) {
                Text(feedback!!, color = HoloGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
            }
            val filteredAch = remember(achCategory) {
                if (achCategory == null) GameCatalog.achievements
                else GameCatalog.achievements.filter { it.category == achCategory?.name }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TabChip("Todos (${GameCatalog.achievements.size})", achCategory == null, WarmGold) { achCategory = null }
                AchievementCategory.entries.forEach { cat ->
                    TabChip(cat.label, achCategory == cat, ElectricViolet) { achCategory = cat }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelGlass)
                            .border(1.dp, WarmGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("RACHA DE INICIO DE SESIÓN", color = WarmGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Días consecutivos: ${safeProfile.loginStreak} · Logros reclamados: ${claimedAch.size}/${GameCatalog.achievements.size}", color = TextPrimary, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.MilitaryTech, null, tint = WarmGold, modifier = Modifier.size(28.dp))
                    }
                }
                items(filteredAch, key = { it.id }) { ach ->
                    val progress = EvolutionCatalog.achievementProgress(ach, safeProfile).coerceAtMost(ach.goal)
                    val done = progress >= ach.goal
                    val claimed = ach.id in claimedAch
                    val extraReward = buildString {
                        if (ach.rewardTitleId != null) append(" · Título")
                        if (ach.rewardFrameId != null) append(" · Marco")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelGlass)
                            .border(1.dp, if (done) HoloGreen else Color(ach.rarity.colorHex).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(ach.title, color = Color(ach.rarity.colorHex), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${ach.description} ($progress/${ach.goal})", color = TextSecondary, fontSize = 10.sp)
                            Text("Premio: +${ach.rewardCoins} Monedas · +${ach.rewardDiamonds} Diamantes$extraReward", color = WarmGold, fontSize = 10.sp)
                        }
                        Button(
                            onClick = { onClaimAchievement(ach) { feedback = it } },
                            enabled = done && !claimed,
                            colors = ButtonDefaults.buttonColors(containerColor = if (claimed) Color(0xFF1F2D4A) else HoloGreen, contentColor = VoidBlack)
                        ) {
                            Text(if (claimed) "RECLAMADO" else "RECLAMAR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierRewardBox(tag: String, label: String, accent: Color, canClaim: Boolean, claimed: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = if (canClaim && !claimed) 0.9f else 0.3f), RoundedCornerShape(8.dp))
            .clickable(enabled = canClaim && !claimed, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(tag, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = accent)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2)
        Spacer(Modifier.height(4.dp))
        when {
            claimed -> Icon(Icons.Default.CheckCircle, "Reclamado", tint = HoloGreen, modifier = Modifier.size(16.dp))
            canClaim -> Text("RECLAMAR", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = HoloGreen)
            else -> Icon(Icons.Default.Lock, "Bloqueado", tint = TextSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun RankingScreen(
    profile: UserProfile?,
    leaderboard: List<PlayerDirectoryEntry>,
    isGuest: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var duelTab by remember { mutableStateOf(false) }
    val myRank = if (duelTab) (profile?.duelRankTierEnum ?: RankTier.BRONZE) else (profile?.rankTierEnum ?: RankTier.BRONZE)
    val myRp = if (duelTab) (profile?.duelRankPoints ?: 100L) else (profile?.rankPoints ?: 100L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = TextPrimary) }
                Icon(Icons.Default.EmojiEvents, null, tint = WarmGold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("CLASIFICATORIA · TEMPORADA 7", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = TextPrimary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabChip("BR", !duelTab, NeonCyan) { duelTab = false }
                TabChip("DUELO DE", duelTab, ElectricViolet) { duelTab = true }
                Icon(Icons.Default.Shield, null, tint = Color(myRank.colorHex), modifier = Modifier.size(22.dp))
                Text("${myRank.label.uppercase()} · $myRp RP", color = Color(myRank.colorHex), fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RankTier.entries) { tier ->
                val isCurrent = tier == myRank
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) Color(tier.colorHex).copy(alpha = 0.2f) else PanelGlass)
                        .border(if (isCurrent) 2.dp else 1.dp, Color(tier.colorHex).copy(alpha = if (isCurrent) 1f else 0.4f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Shield, null, tint = Color(tier.colorHex), modifier = Modifier.size(20.dp))
                    Text(tier.label, color = Color(tier.colorHex), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("${tier.minPoints}+ RP", color = TextSecondary, fontSize = 9.sp)
                    Text("+${tier.rewardCoins}M / +${tier.rewardDiamonds}◆", color = WarmGold, fontSize = 8.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("TABLA GLOBAL DE LÍDERES", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            if (isGuest) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelGlass)
                            .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(16.dp)
                            .testTag("ranking_guest_notice")
                    ) {
                        Text(
                            "Inicia sesión con Google para ver el ranking",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                if (leaderboard.isEmpty()) {
                    item { Text("Cargando clasificación global...", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(12.dp)) }
                }
                items(leaderboard.mapIndexed { idx, e -> idx + 1 to e }) { (pos, entry) ->
                val r = entry.rankTierEnum
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelGlass)
                        .border(1.dp, if (pos <= 3) WarmGold.copy(alpha = 0.65f) else Color(0xFF233252), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("#$pos", color = if (pos <= 3) WarmGold else TextSecondary, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.width(32.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(entry.displayName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                BadgeRow(entry.badgeEnums, compact = true)
                            }
                            Text("${entry.displayRoleEnum.label} · ${entry.wins} Victorias · ${entry.kills} Kills", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(r.label, color = Color(r.colorHex), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("${entry.rankPoints} RP", color = NeonCyan, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else PanelGlass)
            .border(1.dp, if (selected) accent else Color(0xFF233252), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) accent else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    }
}
