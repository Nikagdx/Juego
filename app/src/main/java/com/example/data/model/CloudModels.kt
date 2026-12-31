package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "CyberPilot",
    val gamerTag: String = "PILOT",
    val playerCode: String = "CC-0000",
    // Real server-backed role — permanent OWNER cannot lose OWNER privileges
    val role: String = PlayerRole.PLAYER.id,
    // Visual-only role label shown in Lobby/Profile/Chat (changing this NEVER alters real permissions)
    val displayRole: String = "",
    // Immutable flag anchored to verified OWNER account / owner_registry
    val permanentOwner: Boolean = false,
    val badges: List<String> = emptyList(),
    val coins: Long = 500L,
    val diamonds: Long = 50L,
    val selectedCharacterId: String = CharacterId.KAIRO.id,
    val selectedWeaponId: String = "cyber_ar",
    val selectedSkinId: String = GameCatalog.DEFAULT_SKIN_ID,
    val selectedEmoteId: String = "wave_neon",
    val selectedGliderId: String = "glider_cyber",
    val selectedBackpackId: String = "pack_basic",
    val equippedAttachments: List<String> = emptyList(),
    val avatarBase64: String? = null,
    val ownedSkins: List<String> = listOf(GameCatalog.DEFAULT_SKIN_ID),
    val ownedEmotes: List<String> = listOf("wave_neon"),
    val ownedWeapons: List<String> = listOf("pulse_pistol", "volt_smg", "cyber_ar", "plasma_shotgun", "neon_sniper", "neon_katana", "emp_grenade"),
    val ownedAccessories: List<String> = emptyList(),
    val ownedGliders: List<String> = listOf("glider_cyber"),
    val ownedBackpacks: List<String> = listOf("pack_basic"),
    val ownedAttachments: List<String> = listOf("scope_red_dot", "mag_ext", "grip_tac"),
    val unlockedCharacters: List<String> = CharacterId.entries.map { it.id },
    val suspended: Boolean = false,
    val kills: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val level: Long = 1L,
    val xp: Long = 0L,
    val rankPoints: Long = 100L,
    val battlePassXp: Long = 0L,
    val battlePassPremium: Boolean = false,
    val claimedFreeTiers: List<Long> = emptyList(),
    val claimedPremiumTiers: List<Long> = emptyList(),
    val claimedAchievements: List<String> = emptyList(),
    val claimedMissions: List<String> = emptyList(),
    val missionResetDay: String = "",
    val missionResetWeek: String = "",
    val loginStreak: Long = 1L,
    val lastDailyClaimDay: String = "",
    val clanId: String = "",
    val clanName: String = "",
    // Ultra Evolution 3.0 fields (all backward-compatible with existing Firestore docs)
    val selectedPetId: String = "pet_kitsune",
    val ownedPets: List<String> = listOf("pet_kitsune"),
    val selectedTitleId: String = "title_rookie",
    val unlockedTitles: List<String> = listOf("title_rookie"),
    val selectedFrameId: String = "frame_neon_cyan",
    val unlockedFrames: List<String> = listOf("frame_neon_cyan"),
    val showcaseSkins: List<String> = emptyList(),
    val duelRankPoints: Long = 100L,
    val tournamentsWon: Long = 0L,
    val weaponKillsMap: Map<String, Long> = emptyMap(),
    val characterWinsMap: Map<String, Long> = emptyMap(),
    val mapsPlayed: List<String> = emptyList(),
    val royaleWonIds: List<String> = emptyList(),
    val royaleExcludedByBanner: Map<String, List<String>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /** Real effective permission role — never downgraded by displayRole changes. */
    val roleEnum: PlayerRole
        get() = if (permanentOwner) PlayerRole.OWNER else PlayerRole.fromRaw(role)

    /** Visual role badge displayed to players. */
    val displayRoleEnum: PlayerRole
        get() = if (displayRole.isNotBlank()) PlayerRole.fromRaw(displayRole) else PlayerRole.fromRaw(role)

    val badgeEnums: List<BadgeType> get() = BadgeType.normalize(badges)
    val characterEnum: CharacterId get() = CharacterId.fromRaw(selectedCharacterId)
    val rankTierEnum: RankTier get() = RankTier.fromPoints(rankPoints)
    val duelRankTierEnum: RankTier get() = RankTier.fromPoints(duelRankPoints)
    val effectiveLevel: Int get() = (1 + (xp / 300) + (kills / 5) + (wins * 2)).toInt().coerceAtLeast(level.toInt())
    val battlePassLevel: Int get() = (1 + (battlePassXp / 1500)).toInt().coerceIn(1, 50)
    val winRatePct: Int get() = if (matchesPlayed <= 0L) 0 else ((wins.toFloat() / matchesPlayed.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val kdrFormatted: String get() = String.format("%.2f", if (matchesPlayed <= wins) kills.toFloat() else (kills.toFloat() / (matchesPlayed - wins).coerceAtLeast(1L)))

    fun isPermanentOwnerAccount(authEmail: String?, emailVerified: Boolean): Boolean {
        return permanentOwner || (emailVerified && authEmail.equals(OwnerSecurity.PERMANENT_OWNER_EMAIL, ignoreCase = true))
    }

    fun hasOwnerPanelAccess(authEmail: String?, emailVerified: Boolean, serverStaffRole: String? = null): Boolean {
        return isPermanentOwnerAccount(authEmail, emailVerified) ||
            roleEnum == PlayerRole.OWNER ||
            serverStaffRole == PlayerRole.OWNER.id
    }

    fun hasAdminPanelAccess(authEmail: String?, emailVerified: Boolean, serverStaffRole: String? = null): Boolean {
        return hasOwnerPanelAccess(authEmail, emailVerified, serverStaffRole) ||
            roleEnum == PlayerRole.ADMIN ||
            serverStaffRole == PlayerRole.ADMIN.id
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val gamerTag: String = "",
    val playerCode: String = "",
    val role: String = PlayerRole.PLAYER.id,
    val displayRole: String = "",
    val permanentOwner: Boolean = false,
    val badges: List<String> = emptyList(),
    val avatarBase64: String? = null,
    val online: Boolean = true,
    val suspended: Boolean = false,
    val kills: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val rankPoints: Long = 100L,
    val clanName: String = "",
    val selectedCharacterId: String = CharacterId.KAIRO.id,
    val selectedSkinId: String = GameCatalog.DEFAULT_SKIN_ID,
    val selectedWeaponId: String = "cyber_ar",
    val level: Long = 1L,
    val discoverable: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = if (permanentOwner) PlayerRole.OWNER else PlayerRole.fromRaw(role)
    val displayRoleEnum: PlayerRole get() = if (displayRole.isNotBlank()) PlayerRole.fromRaw(displayRole) else roleEnum
    val badgeEnums: List<BadgeType> get() = BadgeType.normalize(badges)
    val rankTierEnum: RankTier get() = RankTier.fromPoints(rankPoints)
    val characterEnum: CharacterId get() = CharacterId.fromRaw(selectedCharacterId)
    val effectiveLevel: Int get() = (1 + (kills / 5) + (wins * 2)).toInt().coerceAtLeast(level.toInt())
    val winRatePct: Int get() = if (matchesPlayed <= 0L) 0 else ((wins.toFloat() / matchesPlayed.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class MatchHistoryRecord(
    @DocumentId val id: String = "",
    val mode: String = "",
    val mapId: String = "",
    val victory: Boolean = false,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val damage: Long = 0L,
    val accuracyPct: Long = 0L,
    val roundsWon: Long = 0L,
    val roundsLost: Long = 0L,
    val durationSec: Long = 0L,
    val placement: Long = 1L,
    val rpDelta: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val displayName: String = "",
    val playerCode: String = "",
    val status: String = "ACCEPTED",
    val direction: String = "", // INCOMING | OUTGOING | "" (legacy treated as incoming when PENDING)
    val avatarBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isAccepted: Boolean get() = status == "ACCEPTED"
    val isIncomingPending: Boolean get() = status == "PENDING" && direction != "OUTGOING"
    val isOutgoingPending: Boolean get() = status == "PENDING" && direction == "OUTGOING"
}

@Keep
@IgnoreExtraProperties
data class ClanInfo(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val description: String = "",
    val leaderUid: String = "",
    val leaderName: String = "",
    val memberUids: List<String> = emptyList(),
    val totalWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val channel: String = "GLOBAL", // GLOBAL or clanId
    val senderUid: String = "",
    val senderName: String = "",
    val senderDisplayRole: String = "PLAYER",
    val senderBadges: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchInvite(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val mode: String = GameMode.BATTLE_ROYALE.name,
    val teamSize: String = BrTeamSize.DUO.id,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
data class DuoPartner(
    val uid: String = "",
    val displayName: String = "",
    val ready: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class ShopItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ShopCategory.SKIN.id,
    val rarity: String = SkinRarity.RARE.name,
    val itemRefId: String = "",
    val itemType: String = "skin", // skin | weapon | emote | accessory | character | glider | backpack
    val coinPrice: Long = 0L,
    val diamondPrice: Long = 0L,
    val active: Boolean = true,
    val discountPct: Long = 0L
) {
    val rarityEnum: SkinRarity get() = SkinRarity.entries.firstOrNull { it.name == rarity } ?: SkinRarity.RARE
    val categoryEnum: ShopCategory get() = ShopCategory.entries.firstOrNull { it.id == category } ?: ShopCategory.SKIN
    val finalCoinPrice: Long get() = if (coinPrice <= 0) 0 else ((coinPrice * (100 - discountPct.coerceIn(0, 90))) / 100).coerceAtLeast(1)
    val finalDiamondPrice: Long get() = if (diamondPrice <= 0) 0 else ((diamondPrice * (100 - discountPct.coerceIn(0, 90))) / 100).coerceAtLeast(1)
}

@Keep
@IgnoreExtraProperties
data class MailMessage(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val senderName: String = "CYBERCLUB STAFF",
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val skinId: String? = null,
    val emoteId: String? = null,
    val expiresAtLabel: String = "Sin expiración",
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CurrencyTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "",
    val coinsDelta: Long = 0L,
    val diamondsDelta: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val skinId: String? = null,
    val emoteId: String? = null,
    val weaponId: String? = null,
    val maxUses: Long = 1L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val bannerColorHex: String = "#00E5FF",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HeroBalanceOverride(
    @DocumentId val id: String = "",
    val characterId: String = "",
    val primaryCooldownScale: Double = 1.0,
    val secondaryCooldownScale: Double = 1.0,
    val ultimateCooldownScale: Double = 1.0,
    val damageScale: Double = 1.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppServerConfig(
    @DocumentId val id: String = "global",
    val renameCostCoins: Long = 200L,
    val renameCostDiamonds: Long = 0L,
    val maintenanceMode: Boolean = false,
    val announcement: String = "CYBERCLUB V4.0 · Battle Royale activo",
    val defaultBotDifficulty: String = BotDifficulty.EASY.id,
    val botAccuracyScale: Double = 1.0,
    val botReactionScale: Double = 1.0,
    val enabledMaps: List<String> = MapId.entries.map { it.name },
    val lobbyMusicTrack: String = LobbyMusicTrack.CYBERPUNK.id,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MatchRewardTotals(
    val shouldPersist: Boolean = false,
    val isDuel: Boolean = false,
    val winInc: Long = 0L,
    val killsInc: Long = 0L,
    val xpAdded: Long = 0L,
    val battlePassXpAdded: Long = 0L,
    val coinsAdded: Long = 0L,
    val diamondsAdded: Long = 0L,
    val rawRpDelta: Long = 0L,
    val isTournamentWin: Boolean = false,
    val isFinalChampion: Boolean = false
)

object MatchRewardPolicy {
    fun isTraining(mode: GameMode): Boolean = mode == GameMode.TRAINING

    fun clampRankPoints(currentRp: Long, delta: Long): Pair<Long, Long> {
        val safeCurrent = currentRp.coerceAtLeast(0L)
        val next = (safeCurrent + delta).coerceAtLeast(0L)
        return next to (next - safeCurrent)
    }

    fun computeTotals(result: MatchResult, completedRound: TournamentRoundDef?): MatchRewardTotals {
        if (isTraining(result.mode)) {
            return MatchRewardTotals(shouldPersist = false)
        }
        val isDuel = result.mode == GameMode.DUEL_1V1 || result.mode == GameMode.DUEL_2V2
        val tourWin = completedRound != null && result.victory
        val baseXp = result.xpEarned.coerceAtLeast(0L)
        val tourXp = if (tourWin) completedRound!!.rewardXp.coerceAtLeast(0L) else 0L
        val baseCoins = result.coinsEarned.coerceIn(0L, 2000L)
        val tourCoins = if (tourWin) completedRound!!.rewardCoins.coerceIn(0L, 18000L) else 0L
        val tourDiamonds = if (tourWin) completedRound!!.rewardDiamonds.coerceIn(0L, 5000L) else 0L
        return MatchRewardTotals(
            shouldPersist = true,
            isDuel = isDuel,
            winInc = if (result.victory) 1L else 0L,
            killsInc = result.kills.coerceIn(0, 100).toLong(),
            xpAdded = baseXp + tourXp,
            battlePassXpAdded = (baseXp * 0.85).toLong().coerceAtLeast(0L),
            coinsAdded = (baseCoins + tourCoins).coerceIn(0L, 20000L),
            diamondsAdded = tourDiamonds,
            rawRpDelta = result.rpDelta,
            isTournamentWin = tourWin,
            isFinalChampion = tourWin && completedRound?.roundIndex == 2
        )
    }
}

data class MatchSaveOutcome(
    val xpAdded: Long,
    val battlePassXpAdded: Long,
    val coinsAdded: Long,
    val diamondsAdded: Long,
    val appliedRpDelta: Long,
    val newRankPoints: Long
)

sealed interface MatchRewardSaveState {
    data object Idle : MatchRewardSaveState
    data object Saving : MatchRewardSaveState
    data object TrainingNoReward : MatchRewardSaveState
    data class Saved(val outcome: MatchSaveOutcome, val isCloud: Boolean) : MatchRewardSaveState
    data class Error(val message: String) : MatchRewardSaveState
}

