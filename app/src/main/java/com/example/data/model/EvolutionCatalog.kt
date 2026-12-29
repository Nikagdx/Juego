package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AchievementCategory(val label: String) {
    COMBAT("Combate"),
    SURVIVAL("Supervivencia"),
    WEAPONS("Armas"),
    CHARACTERS("Personajes"),
    WINS("Victorias"),
    COMPETITIVE("Competitivo"),
    EXPLORATION("Exploración"),
    COLLECTION("Colección"),
    SECRET("Secretos")
}

enum class PetKind {
    KITSUNE,
    DRONE,
    ONI,
    WOLF
}

@Immutable
data class PetDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val rarity: SkinRarity,
    val kind: PetKind,
    val primaryColor: Long,
    val secondaryColor: Long,
    val accentColor: Long,
    val bonusLabel: String,
    val coinPrice: Long = 0L,
    val diamondPrice: Long = 0L
)

@Immutable
data class TitleDef(
    val id: String,
    val name: String,
    val colorHex: Long,
    val requirementLabel: String
)

@Immutable
data class FrameDef(
    val id: String,
    val name: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val requirementLabel: String
)

@Immutable
data class CustomRoomConfig(
    val roomName: String = "Sala Privada CYBERCLUB",
    val mapId: MapId = MapId.NEON_CITY,
    val mode: GameMode = GameMode.CUSTOM,
    val teamSize: BrTeamSize = BrTeamSize.SOLO,
    val botCount: Int = 8,
    val botDifficulty: BotDifficulty = BotDifficulty.NORMAL,
    val fastZone: Boolean = false,
    val infiniteGloo: Boolean = false,
    val lowGravity: Boolean = false
)

@Immutable
data class TournamentRoundDef(
    val roundIndex: Int,
    val title: String,
    val subtitle: String,
    val mapId: MapId,
    val botCount: Int,
    val botDifficulty: BotDifficulty,
    val rewardCoins: Long,
    val rewardDiamonds: Long,
    val rewardXp: Long
)

@Immutable
data class WeaponMasteryInfo(
    val weapon: WeaponDef,
    val kills: Long,
    val tier: Int,
    val tierLabel: String,
    val nextTierKills: Long,
    val progress: Float
)

@Immutable
data class CharacterMasteryInfo(
    val character: CharacterDef,
    val wins: Long,
    val tier: Int,
    val tierLabel: String,
    val nextTierWins: Long,
    val progress: Float
)

enum class ReplayEventType(val label: String, val colorHex: Long) {
    MATCH_START("Despliegue", 0xFF00E5FF),
    DROP_LAND("Aterrizaje", 0xFF38BDF8),
    KILL("Eliminación", 0xFFFF2A85),
    HEADSHOT("Crítico", 0xFFFFC83D),
    ABILITY("Habilidad", 0xFFA855F7),
    ZONE_SHRINK("Zona Segura", 0xFF00F5A0),
    VICTORY("Victoria", 0xFFFFD84D),
    DEFEAT("Fin de Partida", 0xFFFF4D4D)
}

@Immutable
data class ReplayEventRecord(
    val timeSec: Int,
    val type: ReplayEventType,
    val label: String,
    val weaponId: String = ""
)

@Immutable
data class MatchReplayRecord(
    val id: String,
    val modeLabel: String,
    val mapLabel: String,
    val characterName: String,
    val victory: Boolean,
    val kills: Int,
    val damage: Int,
    val durationSec: Int,
    val events: List<ReplayEventRecord>
)

@Immutable
data class NewsArticle(
    val id: String,
    val tag: String,
    val title: String,
    val summary: String,
    val dateLabel: String,
    val accentHex: Long
)

object EvolutionCatalog {

    val seasonNews: List<NewsArticle> = listOf(
        NewsArticle(
            id = "news_v4_heroes",
            tag = "MODELOS 3D GLB",
            title = "4 Skins 3D Oficiales",
            summary = "Kael_Ronin (gratis para todos), Nova_Valkyrie, Lyra_Archmage y Shade_Demon son las 4 skins 3D activas en Lobby, Tienda, Pase de Batalla y Partida.",
            dateLabel = "Actualizado",
            accentHex = 0xFF00F6FF
        ),
        NewsArticle(
            id = "news_v4_replays",
            tag = "NUEVO SISTEMA",
            title = "Repeticiones Tácticas Locales",
            summary = "Cada partida registra línea de tiempo de aterrizaje, habilidades, críticos y eliminaciones para revisar tu desempeño desde Resultados o Perfil.",
            dateLabel = "V4.0 · Hoy",
            accentHex = 0xFFA855F7
        ),
        NewsArticle(
            id = "news_v4_clanwars",
            tag = "GUERRA DE CLANES",
            title = "Clasificación Semanal de Clanes",
            summary = "Compite con tu clan acumulando victorias y miembros activos para dominar la tabla de Guerra de Clanes en el módulo social.",
            dateLabel = "Temporada 7",
            accentHex = 0xFFFFC83D
        )
    )

    fun clanWarScore(clan: ClanInfo): Long = clan.totalWins * 120L + clan.memberUids.size * 45L

    val pets: List<PetDef> = listOf(
        PetDef(
            id = "pet_kitsune",
            name = "Kitsune Neón",
            subtitle = "Espíritu Zorro Cibernético",
            description = "Acompañante místico de pelaje níveo con marcas carmesí y colas holográficas.",
            rarity = SkinRarity.MYTHIC,
            kind = PetKind.KITSUNE,
            primaryColor = 0xFFF8FAFC,
            secondaryColor = 0xFFFF2A55,
            accentColor = 0xFF00E5FF,
            bonusLabel = "Inicial + Aura Kitsune",
            coinPrice = 0L,
            diamondPrice = 0L
        ),
        PetDef(
            id = "pet_drone",
            name = "Dron Holo-X",
            subtitle = "Unidad de Reconocimiento",
            description = "Micro-dron orbital con núcleo giroscópico cian que vigila el flanco del jugador.",
            rarity = SkinRarity.RARE,
            kind = PetKind.DRONE,
            primaryColor = 0xFF1E293B,
            secondaryColor = 0xFF38BDF8,
            accentColor = 0xFF00E5FF,
            bonusLabel = "Compañero Táctico",
            coinPrice = 550L,
            diamondPrice = 20L
        ),
        PetDef(
            id = "pet_oni",
            name = "Oni Chibi",
            subtitle = "Espíritu Carmesí",
            description = "Pequeño guardián mecha-oni con cuernos dorados y energía plasma.",
            rarity = SkinRarity.EPIC,
            kind = PetKind.ONI,
            primaryColor = 0xFF7F1D1D,
            secondaryColor = 0xFFFF4D4D,
            accentColor = 0xFFFFC83D,
            bonusLabel = "Edición Oni",
            coinPrice = 950L,
            diamondPrice = 45L
        ),
        PetDef(
            id = "pet_wolf",
            name = "Lobo Cyber",
            subtitle = "Centinela Nocturno",
            description = "Lobo biomecánico violeta eléctrico equipado con visor táctico luminoso.",
            rarity = SkinRarity.LEGENDARY,
            kind = PetKind.WOLF,
            primaryColor = 0xFF1E1B4B,
            secondaryColor = 0xFF8B5CF6,
            accentColor = 0xFF00E5FF,
            bonusLabel = "Guardia Legendaria",
            coinPrice = 1450L,
            diamondPrice = 85L
        )
    )

    fun pet(id: String): PetDef = pets.firstOrNull { it.id == id } ?: pets.first()

    val titles: List<TitleDef> = listOf(
        TitleDef("title_rookie", "Novato Neón", 0xFF38BDF8, "Disponible desde el inicio"),
        TitleDef("title_hunter", "Cazador", 0xFFA855F7, "Desbloqueado al alcanzar 25 eliminaciones"),
        TitleDef("title_legend", "Leyenda", 0xFFFFC83D, "Alcanza rango Leyenda o 25 victorias"),
        TitleDef("title_kitsune", "Espíritu Kitsune", 0xFFFF2A85, "Equipar o desbloquear 10 skins"),
        TitleDef("title_creator", "Creador Cyber", 0xFFF472B6, "Nivel 15+ o insignia Creador"),
        TitleDef("title_reaper", "Segador de Almas", 0xFF00F5A0, "Alcanza 100 eliminaciones"),
        TitleDef("title_sharpshooter", "Ojo de Águila", 0xFF00E5FF, "10+ eliminaciones con Francotirador"),
        TitleDef("title_survivor", "Inmortal BR", 0xFFFF6B35, "Juega 30 partidas totales"),
        TitleDef("title_collector", "Coleccionista", 0xFFC084FC, "Desbloquea 15 skins"),
        TitleDef("title_champion", "Campeón Copa Cyber", 0xFFFFD84D, "Gana un Torneo Copa Cyber")
    )

    fun title(id: String): TitleDef = titles.firstOrNull { it.id == id } ?: titles.first()

    val frames: List<FrameDef> = listOf(
        FrameDef("frame_neon_cyan", "Borde Cian Base", 0xFF00E5FF, 0xFF1D4ED8, "Inicial"),
        FrameDef("frame_violet_pulse", "Pulso Violeta", 0xFFA855F7, 0xFFFF2A85, "Nivel 5+"),
        FrameDef("frame_golden_eclipse", "Eclipse Dorado", 0xFFFFC83D, 0xFFFF6B35, "10+ Victorias"),
        FrameDef("frame_crimson_oni", "Oni Carmesí", 0xFFFF2A55, 0xFF7F1D1D, "50+ Eliminaciones"),
        FrameDef("frame_kitsune", "Corona Kitsune", 0xFFF8FAFC, 0xFFFF2A85, "Pase Nivel 10+"),
        FrameDef("frame_starlight", "Estelar Mítico", 0xFF00F5A0, 0xFF00E5FF, "Leyenda / Copa Cyber"),
        FrameDef("frame_lunar_moon", "Banner Lunar", 0xFF60A5FA, 0xFF1E1B4B, "Luck Royale · Agentes Élite")
    )

    fun frame(id: String): FrameDef = frames.firstOrNull { it.id == id } ?: frames.first()

    val tournamentRounds: List<TournamentRoundDef> = listOf(
        TournamentRoundDef(
            roundIndex = 0,
            title = "Ronda 1 · Cuartos Cyber",
            subtitle = "Eliminatoria rápida vs 4 rivales IA en Cyber Arena",
            mapId = MapId.CYBER_ARENA,
            botCount = 4,
            botDifficulty = BotDifficulty.NORMAL,
            rewardCoins = 200L,
            rewardDiamonds = 5L,
            rewardXp = 80L
        ),
        TournamentRoundDef(
            roundIndex = 1,
            title = "Ronda 2 · Semifinal Neón",
            subtitle = "Choque táctico vs 6 rivales IA en Neo City",
            mapId = MapId.NEON_CITY,
            botCount = 6,
            botDifficulty = BotDifficulty.HARD,
            rewardCoins = 380L,
            rewardDiamonds = 15L,
            rewardXp = 150L
        ),
        TournamentRoundDef(
            roundIndex = 2,
            title = "Ronda 3 · Gran Final Eclipse",
            subtitle = "Final de campeonato vs 8 rivales élite en Puerto Cyber",
            mapId = MapId.CYBER_PORT,
            botCount = 8,
            botDifficulty = BotDifficulty.HARD,
            rewardCoins = 750L,
            rewardDiamonds = 35L,
            rewardXp = 300L
        )
    )

    fun isTitleUnlocked(titleId: String, profile: UserProfile): Boolean = when (titleId) {
        "title_rookie" -> true
        "title_hunter" -> profile.kills >= 25 || titleId in profile.unlockedTitles
        "title_legend" -> profile.rankPoints >= RankTier.LEGEND.minPoints || profile.wins >= 25 || titleId in profile.unlockedTitles
        "title_kitsune" -> profile.ownedSkins.size >= 10 || titleId in profile.unlockedTitles
        "title_creator" -> profile.effectiveLevel >= 15 || BadgeType.CREATOR in profile.badgeEnums || profile.roleEnum == PlayerRole.OWNER || titleId in profile.unlockedTitles
        "title_reaper" -> profile.kills >= 100 || titleId in profile.unlockedTitles
        "title_sharpshooter" -> (profile.weaponKillsMap["neon_sniper"] ?: 0L) >= 10L || titleId in profile.unlockedTitles
        "title_survivor" -> profile.matchesPlayed >= 30 || titleId in profile.unlockedTitles
        "title_collector" -> profile.ownedSkins.size >= 15 || titleId in profile.unlockedTitles
        "title_champion" -> profile.tournamentsWon >= 1 || titleId in profile.unlockedTitles
        else -> titleId in profile.unlockedTitles
    }

    fun isFrameUnlocked(frameId: String, profile: UserProfile): Boolean = when (frameId) {
        "frame_neon_cyan" -> true
        "frame_violet_pulse" -> profile.effectiveLevel >= 5 || frameId in profile.unlockedFrames
        "frame_golden_eclipse" -> profile.wins >= 10 || frameId in profile.unlockedFrames
        "frame_crimson_oni" -> profile.kills >= 50 || frameId in profile.unlockedFrames
        "frame_kitsune" -> profile.battlePassLevel >= 10 || frameId in profile.unlockedFrames
        "frame_starlight" -> profile.tournamentsWon >= 1 || profile.rankPoints >= RankTier.LEGEND.minPoints || frameId in profile.unlockedFrames
        else -> frameId in profile.unlockedFrames
    }

    fun weaponMastery(weapon: WeaponDef, profile: UserProfile): WeaponMasteryInfo {
        val kills = profile.weaponKillsMap[weapon.id] ?: 0L
        val thresholds = listOf(0L to "Inicial", 5L to "Bronce", 15L to "Plata", 35L to "Oro", 70L to "Neón", 120L to "Leyenda")
        var tierIdx = 0
        for (i in thresholds.indices) {
            if (kills >= thresholds[i].first) tierIdx = i
        }
        val currentStart = thresholds[tierIdx].first
        val nextGoal = thresholds.getOrNull(tierIdx + 1)?.first ?: 120L
        val progress = if (tierIdx == thresholds.lastIndex) 1f
        else ((kills - currentStart).toFloat() / (nextGoal - currentStart).coerceAtLeast(1L)).coerceIn(0f, 1f)
        return WeaponMasteryInfo(
            weapon = weapon,
            kills = kills,
            tier = tierIdx + 1,
            tierLabel = thresholds[tierIdx].second,
            nextTierKills = nextGoal,
            progress = progress
        )
    }

    fun characterMastery(character: CharacterDef, profile: UserProfile): CharacterMasteryInfo {
        val wins = profile.characterWinsMap[character.id.id] ?: 0L
        val thresholds = listOf(0L to "Recluta", 2L to "Agente", 5L to "Vanguardia", 12L to "Élite", 25L to "Maestro")
        var tierIdx = 0
        for (i in thresholds.indices) {
            if (wins >= thresholds[i].first) tierIdx = i
        }
        val currentStart = thresholds[tierIdx].first
        val nextGoal = thresholds.getOrNull(tierIdx + 1)?.first ?: 25L
        val progress = if (tierIdx == thresholds.lastIndex) 1f
        else ((wins - currentStart).toFloat() / (nextGoal - currentStart).coerceAtLeast(1L)).coerceIn(0f, 1f)
        return CharacterMasteryInfo(
            character = character,
            wins = wins,
            tier = tierIdx + 1,
            tierLabel = thresholds[tierIdx].second,
            nextTierWins = nextGoal,
            progress = progress
        )
    }

    /**
     * 60 Original CYBERCLUB Achievements across all 9 categories.
     * Preserves the 5 original achievement IDs for backward compatibility.
     */
    val achievements60: List<AchievementDef> = listOf(
        // 1. COMBAT (8)
        AchievementDef("ach_first_kill", "Primera Sangre", "Consigue tu primera eliminación en combate.", 1, 200L, 10L, AchievementCategory.COMBAT.name, SkinRarity.COMMON, "kills"),
        AchievementDef("ach_combat_10", "Cazador Callejero", "Alcanza 10 eliminaciones totales.", 10, 320L, 12L, AchievementCategory.COMBAT.name, SkinRarity.COMMON, "kills"),
        AchievementDef("ach_hunter", "Cazador Neón", "Alcanza 25 eliminaciones totales.", 25, 600L, 25L, AchievementCategory.COMBAT.name, SkinRarity.RARE, "kills", rewardTitleId = "title_hunter"),
        AchievementDef("ach_combat_50", "Depredador Urbano", "Elimina a 50 rivales en la arena.", 50, 750L, 30L, AchievementCategory.COMBAT.name, SkinRarity.RARE, "kills", rewardFrameId = "frame_crimson_oni"),
        AchievementDef("ach_combat_100", "Segador de Almas", "Suma 100 eliminaciones verificadas.", 100, 1100L, 45L, AchievementCategory.COMBAT.name, SkinRarity.EPIC, "kills", rewardTitleId = "title_reaper"),
        AchievementDef("ach_combat_250", "Sombra Letal", "Alcanza 250 eliminaciones.", 250, 1600L, 65L, AchievementCategory.COMBAT.name, SkinRarity.LEGENDARY, "kills"),
        AchievementDef("ach_combat_500", "Demonio de Neo City", "Supera las 500 eliminaciones.", 500, 2200L, 95L, AchievementCategory.COMBAT.name, SkinRarity.MYTHIC, "kills"),
        AchievementDef("ach_combat_1000", "Leyenda Milenaria", "Consigue 1000 eliminaciones totales.", 1000, 3500L, 150L, AchievementCategory.COMBAT.name, SkinRarity.MYTHIC, "kills"),

        // 2. SURVIVAL (6)
        AchievementDef("ach_surv_1", "Primer Despliegue", "Completa tu primera partida.", 1, 150L, 8L, AchievementCategory.SURVIVAL.name, SkinRarity.COMMON, "matches"),
        AchievementDef("ach_surv_5", "Superviviente Novato", "Juega 5 partidas totales.", 5, 300L, 12L, AchievementCategory.SURVIVAL.name, SkinRarity.COMMON, "matches"),
        AchievementDef("ach_veteran", "Veterano BR", "Juega 10 partidas totales.", 10, 500L, 20L, AchievementCategory.SURVIVAL.name, SkinRarity.RARE, "matches"),
        AchievementDef("ach_surv_30", "Inmortal BR", "Completa 30 despliegues en combate.", 30, 850L, 35L, AchievementCategory.SURVIVAL.name, SkinRarity.EPIC, "matches", rewardTitleId = "title_survivor"),
        AchievementDef("ach_surv_50", "Guardia Permanente", "Alcanza 50 partidas completadas.", 50, 1250L, 50L, AchievementCategory.SURVIVAL.name, SkinRarity.LEGENDARY, "matches"),
        AchievementDef("ach_surv_100", "Veterano Eterno", "Juega 100 partidas en CYBERCLUB.", 100, 2000L, 85L, AchievementCategory.SURVIVAL.name, SkinRarity.MYTHIC, "matches"),

        // 3. WEAPONS (8)
        AchievementDef("ach_wp_ar", "Maestro del Rifle", "Logra 15 bajas con NX-77 Vórtice.", 15, 450L, 18L, AchievementCategory.WEAPONS.name, SkinRarity.RARE, "wp_cyber_ar"),
        AchievementDef("ach_wp_smg", "Tormenta Subfusil", "Logra 15 bajas con K-45 Tormenta.", 15, 450L, 18L, AchievementCategory.WEAPONS.name, SkinRarity.RARE, "wp_volt_smg"),
        AchievementDef("ach_wp_sg", "Impacto Cercano", "Logra 10 bajas con M-12 Ruptura.", 10, 480L, 20L, AchievementCategory.WEAPONS.name, SkinRarity.EPIC, "wp_plasma_shotgun"),
        AchievementDef("ach_wp_sr", "Ojo de Águila", "Logra 10 bajas con SR-99 Eclipse.", 10, 620L, 28L, AchievementCategory.WEAPONS.name, SkinRarity.EPIC, "wp_neon_sniper", rewardTitleId = "title_sharpshooter"),
        AchievementDef("ach_wp_pistol", "Pulso Letal", "Logra 8 bajas con VX-9 Pulso.", 8, 420L, 15L, AchievementCategory.WEAPONS.name, SkinRarity.RARE, "wp_pulse_pistol"),
        AchievementDef("ach_wp_rail", "Energía Pulsar", "Logra 10 bajas con QR-X Pulsar.", 10, 650L, 30L, AchievementCategory.WEAPONS.name, SkinRarity.LEGENDARY, "wp_rail_nova"),
        AchievementDef("ach_wp_katana", "Filo Cyber", "Logra 5 bajas cuerpo a cuerpo con Katana Neón.", 5, 580L, 25L, AchievementCategory.WEAPONS.name, SkinRarity.EPIC, "wp_neon_katana"),
        AchievementDef("ach_wp_arsenal", "Armero Total", "Posee al menos 7 armas en tu armería.", 7, 700L, 25L, AchievementCategory.WEAPONS.name, SkinRarity.LEGENDARY, "owned_weapons"),

        // 4. CHARACTERS (7)
        AchievementDef("ach_ch_kairo", "Senda Ninja", "Gana 3 partidas con Cyber Ninja.", 3, 450L, 18L, AchievementCategory.CHARACTERS.name, SkinRarity.RARE, "ch_KAIRO"),
        AchievementDef("ach_ch_nova", "Espectro Neón", "Gana 3 partidas con Neon Phantom.", 3, 450L, 18L, AchievementCategory.CHARACTERS.name, SkinRarity.RARE, "ch_NOVA"),
        AchievementDef("ach_ch_solar", "Bastión Dorado", "Gana 3 partidas con Golden Titan.", 3, 520L, 22L, AchievementCategory.CHARACTERS.name, SkinRarity.EPIC, "ch_SOLAR"),
        AchievementDef("ach_ch_inferno", "Furia de Brasa", "Gana 3 partidas con Fire Reaper.", 3, 520L, 22L, AchievementCategory.CHARACTERS.name, SkinRarity.EPIC, "ch_INFERNO"),
        AchievementDef("ach_ch_lyra", "Sombra Tóxica", "Gana 3 partidas con Ghost Assassin.", 3, 520L, 22L, AchievementCategory.CHARACTERS.name, SkinRarity.EPIC, "ch_LYRA"),
        AchievementDef("ach_ch_frost", "Corazón Glacial", "Gana 3 partidas con Ice Warrior.", 3, 520L, 22L, AchievementCategory.CHARACTERS.name, SkinRarity.EPIC, "ch_FROST"),
        AchievementDef("ach_ch_versatile", "Maestro de Héroes", "Suma 10 victorias combinadas entre héroes.", 10, 1000L, 45L, AchievementCategory.CHARACTERS.name, SkinRarity.LEGENDARY, "char_wins_total"),

        // 5. WINS (7)
        AchievementDef("ach_win_1", "Primera Victoria", "Gana tu primera partida.", 1, 300L, 15L, AchievementCategory.WINS.name, SkinRarity.COMMON, "wins"),
        AchievementDef("ach_win_3", "Racha Ganadora", "Alcanza 3 victorias totales.", 3, 500L, 22L, AchievementCategory.WINS.name, SkinRarity.RARE, "wins"),
        AchievementDef("ach_winner", "Campeón Cyber", "Gana 5 partidas en cualquier modo.", 5, 800L, 35L, AchievementCategory.WINS.name, SkinRarity.RARE, "wins"),
        AchievementDef("ach_win_10", "Dominador Eclipse", "Consigue 10 victorias.", 10, 1100L, 45L, AchievementCategory.WINS.name, SkinRarity.EPIC, "wins", rewardFrameId = "frame_golden_eclipse"),
        AchievementDef("ach_win_25", "Corona Suprema", "Alcanza 25 victorias.", 25, 1600L, 70L, AchievementCategory.WINS.name, SkinRarity.LEGENDARY, "wins", rewardTitleId = "title_legend"),
        AchievementDef("ach_win_50", "Monarca del Club", "Supera las 50 victorias.", 50, 2400L, 110L, AchievementCategory.WINS.name, SkinRarity.MYTHIC, "wins"),
        AchievementDef("ach_win_cup", "Campeón de Copa", "Gana una edición completa de la Copa Cyber.", 1, 1500L, 60L, AchievementCategory.WINS.name, SkinRarity.LEGENDARY, "tournaments", rewardTitleId = "title_champion"),

        // 6. COMPETITIVE (6)
        AchievementDef("ach_rp_silver", "Ascenso Plata", "Alcanza 400 RP en BR-Clasificatoria.", 400, 350L, 15L, AchievementCategory.COMPETITIVE.name, SkinRarity.COMMON, "rp"),
        AchievementDef("ach_rp_gold", "Brillo de Oro", "Alcanza 900 RP en BR-Clasificatoria.", 900, 550L, 24L, AchievementCategory.COMPETITIVE.name, SkinRarity.RARE, "rp"),
        AchievementDef("ach_rp_plat", "Acero Platino", "Alcanza 1500 RP en BR-Clasificatoria.", 1500, 800L, 35L, AchievementCategory.COMPETITIVE.name, SkinRarity.EPIC, "rp"),
        AchievementDef("ach_rp_dia", "Diamante Neón", "Alcanza 2200 RP en BR-Clasificatoria.", 2200, 1200L, 55L, AchievementCategory.COMPETITIVE.name, SkinRarity.LEGENDARY, "rp"),
        AchievementDef("ach_rp_master", "Gran Maestro", "Alcanza 3000 RP en BR-Clasificatoria.", 3000, 1900L, 90L, AchievementCategory.COMPETITIVE.name, SkinRarity.MYTHIC, "rp", rewardFrameId = "frame_starlight"),
        AchievementDef("ach_de_rank", "Rey del Duelo", "Alcanza 900 RP en DE-Clasificatoria (1v1/2v2).", 900, 900L, 40L, AchievementCategory.COMPETITIVE.name, SkinRarity.EPIC, "duel_rp"),

        // 7. EXPLORATION (6)
        AchievementDef("ach_map_2", "Viajero Urbano", "Combate en 2 mapas distintos.", 2, 260L, 10L, AchievementCategory.EXPLORATION.name, SkinRarity.COMMON, "maps"),
        AchievementDef("ach_map_4", "Explorador Cyber", "Combate en 4 mapas distintos.", 4, 480L, 20L, AchievementCategory.EXPLORATION.name, SkinRarity.RARE, "maps"),
        AchievementDef("ach_map_6", "Cartógrafo Táctico", "Combate en 6 mapas distintos.", 6, 750L, 32L, AchievementCategory.EXPLORATION.name, SkinRarity.EPIC, "maps"),
        AchievementDef("ach_map_all", "Conquistador del Mundo", "Completa partidas en los 7 mapas.", 7, 1200L, 55L, AchievementCategory.EXPLORATION.name, SkinRarity.LEGENDARY, "maps"),
        AchievementDef("ach_clan_join", "Hermandad Cyber", "Únete o funda un Clan oficial.", 1, 350L, 15L, AchievementCategory.EXPLORATION.name, SkinRarity.RARE, "clan"),
        AchievementDef("ach_streak_3", "Asistencia Fiel", "Mantén una racha diaria de 3 días.", 3, 450L, 20L, AchievementCategory.EXPLORATION.name, SkinRarity.RARE, "streak"),

        // 8. COLLECTION (7)
        AchievementDef("ach_col_3", "Estilo Propio", "Desbloquea 3 skins en tu inventario.", 3, 380L, 15L, AchievementCategory.COLLECTION.name, SkinRarity.COMMON, "owned_skins"),
        AchievementDef("ach_collector", "Coleccionista", "Desbloquea 5 skins o atuendos.", 5, 700L, 30L, AchievementCategory.COLLECTION.name, SkinRarity.RARE, "owned_skins"),
        AchievementDef("ach_col_10", "Espíritu Kitsune", "Reúne 10 skins en tu colección.", 10, 1050L, 45L, AchievementCategory.COLLECTION.name, SkinRarity.EPIC, "owned_skins", rewardTitleId = "title_kitsune"),
        AchievementDef("ach_col_15", "Armario Supremo", "Reúne 15 skins en tu colección.", 15, 1450L, 65L, AchievementCategory.COLLECTION.name, SkinRarity.LEGENDARY, "owned_skins", rewardTitleId = "title_collector"),
        AchievementDef("ach_col_25", "Archivista Mítico", "Reúne 25 skins exclusivas y anime.", 25, 2200L, 100L, AchievementCategory.COLLECTION.name, SkinRarity.MYTHIC, "owned_skins"),
        AchievementDef("ach_pets_2", "Amigo Fiel", "Desbloquea al menos 2 mascotas 3D.", 2, 600L, 25L, AchievementCategory.COLLECTION.name, SkinRarity.EPIC, "owned_pets"),
        AchievementDef("ach_gliders_2", "Cielo Abierto", "Desbloquea 2 planeadores BR.", 2, 500L, 20L, AchievementCategory.COLLECTION.name, SkinRarity.RARE, "owned_gliders"),

        // 9. SECRET (5)
        AchievementDef("ach_sec_lvl5", "Despertar Neón", "Alcanza el Nivel 5 de jugador.", 5, 350L, 15L, AchievementCategory.SECRET.name, SkinRarity.RARE, "level", rewardFrameId = "frame_violet_pulse"),
        AchievementDef("ach_sec_lvl15", "Veterano Iluminado", "Alcanza el Nivel 15 de jugador.", 15, 850L, 38L, AchievementCategory.SECRET.name, SkinRarity.EPIC, "level", rewardTitleId = "title_creator"),
        AchievementDef("ach_sec_lvl30", "Ascensión 3.0", "Alcanza el Nivel 30 de jugador.", 30, 1500L, 70L, AchievementCategory.SECRET.name, SkinRarity.LEGENDARY, "level"),
        AchievementDef("ach_sec_pass10", "Pase Temporada 7", "Alcanza el nivel 10 del Pase de Batalla.", 10, 900L, 42L, AchievementCategory.SECRET.name, SkinRarity.EPIC, "pass_level", rewardFrameId = "frame_kitsune"),
        AchievementDef("ach_sec_showcase", "Vitrina Estelar", "Exhibe 3 skins en tu Vitrina del Perfil.", 3, 600L, 25L, AchievementCategory.SECRET.name, SkinRarity.EPIC, "showcase")
    )

    fun achievementProgress(def: AchievementDef, profile: UserProfile): Int = when (def.metric) {
        "kills" -> profile.kills.toInt()
        "matches" -> profile.matchesPlayed.toInt()
        "wins" -> profile.wins.toInt()
        "tournaments" -> profile.tournamentsWon.toInt()
        "rp" -> profile.rankPoints.toInt()
        "duel_rp" -> profile.duelRankPoints.toInt()
        "maps" -> profile.mapsPlayed.size
        "clan" -> if (profile.clanId.isNotBlank()) 1 else 0
        "streak" -> profile.loginStreak.toInt()
        "owned_skins" -> profile.ownedSkins.size
        "owned_weapons" -> profile.ownedWeapons.size
        "owned_pets" -> profile.ownedPets.size
        "owned_gliders" -> profile.ownedGliders.size
        "level" -> profile.effectiveLevel
        "pass_level" -> profile.battlePassLevel
        "showcase" -> profile.showcaseSkins.size
        "char_wins_total" -> profile.characterWinsMap.values.sum().toInt()
        else -> when {
            def.metric.startsWith("wp_") -> {
                val wpId = def.metric.removePrefix("wp_")
                (profile.weaponKillsMap[wpId] ?: 0L).toInt()
            }
            def.metric.startsWith("ch_") -> {
                val chId = def.metric.removePrefix("ch_")
                (profile.characterWinsMap[chId] ?: 0L).toInt()
            }
            else -> 0
        }
    }
}
