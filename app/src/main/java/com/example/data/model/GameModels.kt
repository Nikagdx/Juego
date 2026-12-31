package com.example.data.model

import androidx.compose.runtime.Immutable

object OwnerSecurity {
    const val PERMANENT_OWNER_EMAIL = "itachigdx@gmail.com"
}

enum class BadgeType(val id: String, val label: String) {
    VERIFIED("VERIFIED", "VERIFIED"),
    CREATOR("CREATOR", "CREATOR"),
    VERIFIED_VIP("VERIFIED_VIP", "VIP"),
    VERIFIED_ELITE("VERIFIED_ELITE", "ELITE");

    companion object {
        fun normalize(raw: List<String>): List<BadgeType> {
            val result = raw.mapNotNull { value ->
                entries.firstOrNull { it.id == value }
            }.toMutableSet()
            // CREATOR badge automatically includes VERIFIED badge
            if (BadgeType.CREATOR in result) {
                result.add(BadgeType.VERIFIED)
            }
            return entries.filter { it in result }
        }
    }
}

enum class PlayerRole(val id: String, val label: String) {
    OWNER("OWNER", "OWNER"),
    ADMIN("ADMIN", "ADMIN"),
    CREATOR("CREATOR", "CREATOR"),
    VERIFIED("VERIFIED", "VERIFIED"),
    PLAYER("PLAYER", "PLAYER");

    val canAccessAdminPanel: Boolean
        get() = this == OWNER || this == ADMIN

    companion object {
        fun fromRaw(raw: String?): PlayerRole =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PLAYER
    }
}

enum class RankTier(
    val id: String,
    val label: String,
    val minPoints: Int,
    val colorHex: Long,
    val rewardCoins: Long,
    val rewardDiamonds: Long
) {
    BRONZE("BRONZE", "Bronce", 0, 0xFFCD7F32, 300L, 10L),
    SILVER("SILVER", "Plata", 400, 0xFFCBD5E1, 500L, 20L),
    GOLD("GOLD", "Oro", 900, 0xFFFFC83D, 800L, 35L),
    PLATINUM("PLATINUM", "Platino", 1500, 0xFF38BDF8, 1200L, 55L),
    DIAMOND("DIAMOND", "Diamante", 2200, 0xFF00E5FF, 1800L, 85L),
    MASTER("MASTER", "Maestro", 3000, 0xFFA855F7, 2600L, 130L),
    LEGEND("LEGEND", "Leyenda", 4000, 0xFFFF2A85, 4000L, 220L);

    companion object {
        fun fromPoints(rp: Long): RankTier =
            entries.lastOrNull { rp >= it.minPoints } ?: BRONZE
    }
}

enum class CharacterId(val id: String) {
    // Stable IDs preserved for backward compatibility with existing Firestore accounts
    KAIRO("KAIRO"),
    NOVA("NOVA"),
    VOLT("VOLT"),
    LYRA("LYRA"),
    AEGIS("AEGIS"),
    BLITZ("BLITZ"),
    // V4.0 Battle Royale & Blocky 3D Collection
    SOLAR("SOLAR"),
    SHADOW("SHADOW"),
    FROST("FROST"),
    INFERNO("INFERNO"),
    PILOT("PILOT"),
    // Ultra Evolution 4.0 — Cyber-Fantasy 4 Original Collection
    KUROHA("KUROHA"),
    AETHERIS("AETHERIS"),
    LILITHX("LILITHX"),
    LUMINA("LUMINA");

    companion object {
        fun fromRaw(raw: String?): CharacterId =
            entries.firstOrNull { it.id == raw } ?: KAIRO
    }
}

enum class AbilitySlot { PRIMARY, SECONDARY, ULTIMATE }

enum class AbilityKind {
    // CYBER NINJA (KAIRO)
    CAMOUFLAGE,
    DASH,
    SHADOW_STRIKE,
    // NEON PHANTOM (NOVA)
    SCANNER,
    HOLOGRAM,
    GHOST_ZONE,
    // NEON SAMURAI (VOLT)
    ENERGY_SHIELD,
    NEON_SLASH,
    NEON_STORM,
    // GHOST ASSASSIN (LYRA)
    TOXIC_CLOUD,
    SENSOR_TRAP,
    TOXIC_STORM,
    // ROYAL GUARDIAN (AEGIS)
    BARRIER,
    SHOCK_PULSE,
    PLASMA_DOME,
    // URBAN SOLDIER (BLITZ)
    SHORT_TELEPORT,
    BEACON_MARKER,
    QUANTUM_FIELD
}

@Immutable
data class AbilityDef(
    val slot: AbilitySlot,
    val kind: AbilityKind,
    val name: String,
    val description: String,
    val cooldownSec: Float,
    val durationSec: Float,
    val energyCost: Float
)

@Immutable
data class CharacterDef(
    val id: CharacterId,
    val name: String,
    val codename: String,
    val roleLabel: String,
    val suitDescription: String,
    val activeAbilityName: String,
    val activeAbilityDesc: String,
    val passiveAbilityName: String,
    val passiveAbilityDesc: String,
    val abilityCooldownSec: Float,
    val abilityDurationSec: Float,
    val primaryAbility: AbilityDef,
    val secondaryAbility: AbilityDef,
    val ultimateAbility: AbilityDef,
    val baseHp: Float = 100f,
    val baseSpeedMult: Float = 1.0f,
    val suitPrimaryColor: Long,
    val suitSecondaryColor: Long,
    val neonTrimColor: Long,
    val skinColor: Long,
    val visorColor: Long,
    val hairColor: Long = 0xFF141824,
    val rarity: SkinRarity = SkinRarity.COMMON,
    val accessoryTag: String = "MASK", // MASK | HOOD | CROWN | HELMET | CAPE | HORNS | GLASSES | CF_*
    val isCyberFantasy4: Boolean = false
)

enum class SkinRarity(val label: String, val colorHex: Long) {
    COMMON("Común", 0xFF94A3B8),
    RARE("Rara", 0xFF38BDF8),
    EPIC("Épica", 0xFFA855F7),
    LEGENDARY("Legendaria", 0xFFFFC83D),
    MYTHIC("Mítica", 0xFFFF2A85),
    EXCLUSIVE("Exclusiva", 0xFF00E5FF),
    LIMITED("Temporal", 0xFF00F5A0),
    CREATOR("Creador", 0xFFF472B6),
    ADMIN("Admin", 0xFFFF4D4D)
}

@Immutable
data class SkinDef(
    val id: String,
    val name: String,
    val rarity: SkinRarity,
    val primaryColor: Long,
    val secondaryColor: Long,
    val neonTrimColor: Long,
    val description: String,
    val accessoryTag: String = "MASK",
    val hairColor: Long? = null,
    val visorColor: Long? = null,
    val auraColor: Long? = null,
    val energyWings: Boolean = false,
    val longCoat: Boolean = false,
    val broadShoulders: Boolean = false,
    val scarfColor: Long? = null,
    val reactorCore: Boolean = false,
    val isNewV5: Boolean = false,
    val isCyberFantasy4: Boolean = false,
    val detailTag: String = ""
)

@Immutable
data class GliderDef(
    val id: String,
    val name: String,
    val rarity: SkinRarity,
    val primaryColor: Long,
    val trimColor: Long
)

enum class PreviewAnimMode(val label: String) {
    IDLE("Espera"),
    RUN("Correr"),
    JUMP("Saltar"),
    FIRE("Disparar"),
    ABILITY("Habilidad"),
    VICTORY("Victoria")
}

enum class ShopCategory(val id: String, val label: String) {
    CHARACTER("CHARACTER", "Personajes"),
    SKIN("SKIN", "Skins"),
    WEAPON("WEAPON", "Armas"),
    PET("PET", "Mascotas"),
    ACCESSORY("ACCESSORY", "Accesorios"),
    EMOTE("EMOTE", "Emotes"),
    BACKPACK("BACKPACK", "Mochilas"),
    GLIDER("GLIDER", "Paracaídas"),
    EFFECT("EFFECT", "Efectos"),
    BUNDLE("BUNDLE", "Paquetes"),
    OFFER("OFFER", "Ofertas")
}

enum class BotDifficulty(
    val id: String,
    val label: String,
    val reactionDelaySec: Float,
    val aimSpreadDeg: Float,
    val fireBurstChance: Float,
    val strafeSpeedMult: Float,
    val usesCover: Boolean,
    val seesThroughCloak: Boolean,
    val damageMult: Float
) {
    EASY("EASY", "Fácil", 1.15f, 11.5f, 0.28f, 0.58f, false, false, 0.52f),
    NORMAL("NORMAL", "Normal", 0.62f, 6.4f, 0.52f, 0.85f, true, false, 0.78f),
    HARD("HARD", "Difícil", 0.34f, 3.6f, 0.74f, 1.05f, true, false, 1.0f),
    EXTREME("EXTREME", "Extremo", 0.18f, 2.0f, 0.88f, 1.18f, true, false, 1.15f);

    companion object {
        fun fromRaw(raw: String?): BotDifficulty =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: EASY
    }
}

enum class AimAssistLevel(val id: String, val label: String, val coneDeg: Float, val pullStrength: Float) {
    LOW("LOW", "Bajo", 4.5f, 0.16f),
    MEDIUM("MEDIUM", "Medio", 7.5f, 0.30f),
    HIGH("HIGH", "Alto", 10.5f, 0.45f);

    companion object {
        fun fromRaw(raw: String?): AimAssistLevel =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class LobbyMusicTrack(val id: String, val label: String) {
    CYBERPUNK("CYBERPUNK", "Cyberpunk"),
    ELECTRONIC("ELECTRONIC", "Electrónica"),
    AMBIENT("AMBIENT", "Ambiental");

    companion object {
        fun fromRaw(raw: String?): LobbyMusicTrack =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CYBERPUNK
    }
}

enum class BrTeamSize(val id: String, val size: Int, val label: String) {
    SOLO("SOLO", 1, "SOLO"),
    DUO("DUO", 2, "DÚO"),
    SQUAD("SQUAD", 4, "ESCUADRÓN 4");

    companion object {
        fun fromRaw(raw: String?): BrTeamSize =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SOLO
    }
}

enum class BrPhase(val label: String) {
    NONE(""),
    LOBBY_WAIT("SALA DE ESPERA"),
    DROPSHIP("NAVE DE DESPLIEGUE"),
    PARACHUTE("PARACAÍDAS"),
    ACTIVE("EN COMBATE"),
    SPECTATING("ESPECTADOR"),
    FINISHED("FINALIZADO")
}

enum class AttachmentSlot(val label: String) {
    SCOPE("Mira"),
    SUPPRESSOR("Silenciador"),
    MAGAZINE("Cargador"),
    GRIP("Empuñadura"),
    STOCK("Culata")
}

@Immutable
data class WeaponAttachment(
    val id: String,
    val name: String,
    val slot: AttachmentSlot,
    val damageBonus: Int = 0,
    val spreadMult: Float = 1f,
    val rangeBonus: Float = 0f,
    val magBonus: Int = 0,
    val recoilMult: Float = 1f
)

@Immutable
data class SeasonMission(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val goal: Int,
    val rewardCoins: Long,
    val rewardDiamonds: Long,
    val isDaily: Boolean,
    val isPremiumPass: Boolean = false,
    val xpReward: Long = 120L
)

@Immutable
data class BattlePassTier(
    val level: Int,
    val xpRequired: Long,
    val freeLabel: String,
    val freeCoins: Long = 0L,
    val freeDiamonds: Long = 0L,
    val freeSkinId: String? = null,
    val premiumLabel: String,
    val premiumCoins: Long = 0L,
    val premiumDiamonds: Long = 0L,
    val premiumSkinId: String? = null,
    val premiumGliderId: String? = null,
    val premiumEmoteId: String? = null
)

@Immutable
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val goal: Int,
    val rewardCoins: Long,
    val rewardDiamonds: Long,
    val category: String = "COMBAT",
    val rarity: SkinRarity = SkinRarity.RARE,
    val metric: String = "kills",
    val rewardTitleId: String? = null,
    val rewardFrameId: String? = null
)

object GameCatalog {
    val characters: List<CharacterDef> = listOf(
        CharacterDef(
            id = CharacterId.KAIRO,
            name = "CYBER NINJA",
            codename = "Kairo · Rayo Azul",
            roleLabel = "Asesino",
            suitDescription = "Sudadera negra con rayos azul eléctrico, máscara táctica, cabello oscuro en puntas y tenis urbanos.",
            activeAbilityName = "Camuflaje",
            activeAbilityDesc = "Parcialmente invisible por 5s y rompe el fijado de los bots.",
            passiveAbilityName = "Movilidad",
            passiveAbilityDesc = "Recuperación rápida tras deslizarse y +12% velocidad agachado.",
            abilityCooldownSec = 16f,
            abilityDurationSec = 5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.CAMOUFLAGE, "Camuflaje", "Invisibilidad parcial durante 5s.", 16f, 5f, 25f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.DASH, "Dash", "Carrera rápida hacia delante.", 8f, 0.35f, 15f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.SHADOW_STRIKE, "Shadow Strike", "Golpe de energía con reposicionamiento.", 28f, 1.2f, 55f),
            baseHp = 100f, baseSpeedMult = 1.05f,
            suitPrimaryColor = 0xFF101828, suitSecondaryColor = 0xFF0A0F1A, neonTrimColor = 0xFF00C2FF,
            skinColor = 0xFFE2B490, visorColor = 0xFF00E5FF, hairColor = 0xFF0B0E18,
            rarity = SkinRarity.LEGENDARY, accessoryTag = "MASK"
        ),
        CharacterDef(
            id = CharacterId.KUROHA,
            name = "KUROHA",
            codename = "Kuroha · Hoja Escolar",
            roleLabel = "Espadachín",
            suitDescription = "Uniforme escolar oscuro con chaleco marino y filo dorado, lazo carmesí, falda plisada, halo amarillo, dron orbital y katana áurea.",
            activeAbilityName = "Corte Relámpago",
            activeAbilityDesc = "Impulso rápido hacia delante con katana cargada.",
            passiveAbilityName = "Paso Ágil",
            passiveAbilityDesc = "+14% velocidad en carrera táctica y agilidad escolar.",
            abilityCooldownSec = 10f, abilityDurationSec = 0.45f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.DASH, "Corte Relámpago", "Impulso rápido hacia delante.", 8f, 0.4f, 16f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SCANNER, "Dron Orbital", "Orbe satelital revela enemigos cercanos 5.5s.", 14f, 5.5f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.NEON_STORM, "Estallido Katana", "Descarga radial áurea de katana.", 30f, 2.0f, 58f),
            baseHp = 102f, baseSpeedMult = 1.05f,
            suitPrimaryColor = 0xFF1E223A, suitSecondaryColor = 0xFF9FB4E8, neonTrimColor = 0xFFFFD60A,
            skinColor = 0xFFFADDD0, visorColor = 0xFFC25E28, hairColor = 0xFF211C4A,
            rarity = SkinRarity.MYTHIC, accessoryTag = "CF_KUROHA", isCyberFantasy4 = true
        ),
        CharacterDef(
            id = CharacterId.AETHERIS,
            name = "SERAPHINA",
            codename = "Aetheris · Serafín Cyber",
            roleLabel = "Asalto Aéreo",
            suitDescription = "Cabello blanco plateado, visor LED cian sobre ojos heterocromáticos, alas de cristal cian, bodysuit azul con cintas y katana luminosa.",
            activeAbilityName = "Velo Serafín",
            activeAbilityDesc = "Escudo fotónico frontal (+55) y estabilidad energética.",
            passiveAbilityName = "Alas Cian",
            passiveAbilityDesc = "Mitiga 12% del daño recibido con escudo activo.",
            abilityCooldownSec = 16f, abilityDurationSec = 6f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.ENERGY_SHIELD, "Velo Serafín", "Escudo fotónico frontal (+55).", 16f, 6f, 24f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.NEON_SLASH, "Hoja Fotónica", "Corte de energía cian cercano.", 9f, 0.45f, 18f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.QUANTUM_FIELD, "Dominio Serafín", "Campo cuántico que acelera recarga y cadencia.", 30f, 6.5f, 60f),
            baseHp = 104f, baseSpeedMult = 1.04f,
            suitPrimaryColor = 0xFF1D4E9E, suitSecondaryColor = 0xFF2B2058, neonTrimColor = 0xFF00F6FF,
            skinColor = 0xFFFCE0D5, visorColor = 0xFF00F6FF, hairColor = 0xFFECEFF4,
            rarity = SkinRarity.MYTHIC, accessoryTag = "CF_AETHERIS", isCyberFantasy4 = true
        ),
        CharacterDef(
            id = CharacterId.LILITHX,
            name = "NOCTIS",
            codename = "LilithX · Dama Carmesí",
            roleLabel = "Hechicera",
            suitDescription = "Vestido gótico índigo con filigrana plateada y hojas carmesí, cuernos curvos con puntas rosadas, capa oscura y plataformas blancas.",
            activeAbilityName = "Velo Carmesí",
            activeAbilityDesc = "Ocultamiento espectral parcial durante 5s.",
            passiveAbilityName = "Aura Gótica",
            passiveAbilityDesc = "+12% sigilo y movilidad agachada.",
            abilityCooldownSec = 16f, abilityDurationSec = 5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.CAMOUFLAGE, "Velo Carmesí", "Invisibilidad parcial por 5s.", 16f, 5f, 24f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.HOLOGRAM, "Espejismo Noctis", "Proyecta un señuelo ilusorio.", 13f, 7f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.GHOST_ZONE, "Eclipse Carmesí", "Zona nocturna de interferencia visual.", 30f, 7f, 58f),
            baseHp = 100f, baseSpeedMult = 1.03f,
            suitPrimaryColor = 0xFF393678, suitSecondaryColor = 0xFF141322, neonTrimColor = 0xFFFF4D8D,
            skinColor = 0xFFFCDBD0, visorColor = 0xFFE11D48, hairColor = 0xFF421C68,
            rarity = SkinRarity.LEGENDARY, accessoryTag = "CF_LILITHX", isCyberFantasy4 = true
        ),
        CharacterDef(
            id = CharacterId.LUMINA,
            name = "CELESTIA",
            codename = "Lumina · Princesa Astral",
            roleLabel = "Soporte",
            suitDescription = "Corona gótica con halo pastel rosa, coleta rubia crema con mechón menta, vestido lolita blanco-rosa, borlas doradas y báculo astral.",
            activeAbilityName = "Égida Astral",
            activeAbilityDesc = "Despliega una barrera luminosa y suma +30 de escudo.",
            passiveAbilityName = "Gracia Real",
            passiveAbilityDesc = "+15% mitigación defensiva junto a barreras.",
            abilityCooldownSec = 17f, abilityDurationSec = 7.5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.BARRIER, "Égida Astral", "Barrera luminosa y +30 escudo.", 17f, 7.5f, 24f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SHOCK_PULSE, "Pulso Estelar", "Onda repulsora contra rivales cercanos.", 11f, 0.5f, 18f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.PLASMA_DOME, "Santuario Astral", "Cúpula protectora astral de equipo.", 32f, 7f, 62f),
            baseHp = 108f, baseSpeedMult = 0.99f,
            suitPrimaryColor = 0xFFFDF0F5, suitSecondaryColor = 0xFFEFB6DC, neonTrimColor = 0xFFF48FB1,
            skinColor = 0xFFFCE2D6, visorColor = 0xFF2563EB, hairColor = 0xFFF5E6C4,
            rarity = SkinRarity.MYTHIC, accessoryTag = "CF_LUMINA", isCyberFantasy4 = true
        ),
        CharacterDef(
            id = CharacterId.NOVA,
            name = "NEON PHANTOM",
            codename = "Nova · Espectro",
            roleLabel = "Explorador",
            suitDescription = "Traje violeta-neón con capucha cibernética y escáner táctico dorsal.",
            activeAbilityName = "Escáner",
            activeAbilityDesc = "Detecta enemigos cercanos en 3D y minimapa durante 6s.",
            passiveAbilityName = "Detección",
            passiveAbilityDesc = "Alerta automática cuando un enemigo se acerca demasiado.",
            abilityCooldownSec = 15f, abilityDurationSec = 6f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.SCANNER, "Escáner", "Revela enemigos cercanos 6s.", 15f, 6f, 22f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.HOLOGRAM, "Dron/Holo", "Despliega un señuelo de reconocimiento.", 13f, 7f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.GHOST_ZONE, "Ghost Zone", "Zona temporal de interferencia visual.", 30f, 7f, 60f),
            baseHp = 98f, baseSpeedMult = 1.04f,
            suitPrimaryColor = 0xFF3B1E6E, suitSecondaryColor = 0xFF1A0F33, neonTrimColor = 0xFFC084FC,
            skinColor = 0xFFE2B49A, visorColor = 0xFFFF2A85, hairColor = 0xFF281242,
            rarity = SkinRarity.EPIC, accessoryTag = "HOOD"
        ),
        CharacterDef(
            id = CharacterId.BLITZ,
            name = "URBAN SOLDIER",
            codename = "Blitz · Táctico",
            roleLabel = "Táctico",
            suitDescription = "Uniforme táctico negro-carmesí con chaleco reforzado y lentes neón.",
            activeAbilityName = "Teletransporte Corto",
            activeAbilityDesc = "Se desplaza rápido hacia delante para flanquear.",
            passiveAbilityName = "Recarga",
            passiveAbilityDesc = "+22% velocidad de recarga y manejo al cambiar de arma.",
            abilityCooldownSec = 14f, abilityDurationSec = 0.4f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.SHORT_TELEPORT, "Carrera Ráp.", "Salto táctico hacia delante.", 14f, 0.4f, 24f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.BEACON_MARKER, "Marcador", "Marca una ubicación táctica.", 10f, 9f, 12f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.QUANTUM_FIELD, "Quantum Field", "Campo que acelera recarga y cadencia.", 30f, 6f, 60f),
            baseHp = 100f, baseSpeedMult = 1.03f,
            suitPrimaryColor = 0xFF2E384B, suitSecondaryColor = 0xFF141923, neonTrimColor = 0xFFFF2A85,
            skinColor = 0xFFB98061, visorColor = 0xFFFF4D6D, hairColor = 0xFF1E1A18,
            rarity = SkinRarity.COMMON, accessoryTag = "HELMET"
        ),
        CharacterDef(
            id = CharacterId.SOLAR,
            name = "GOLDEN TITAN",
            codename = "Titan · Aureo",
            roleLabel = "Defensor",
            suitDescription = "Armadura dorada y obsidiana de alta resistencia con corona luminosa.",
            activeAbilityName = "Escudo Dorado",
            activeAbilityDesc = "Genera una barrera frontal y escudo extra.",
            passiveAbilityName = "Blindaje",
            passiveAbilityDesc = "Mitigación adicional de daño con chaleco equipado.",
            abilityCooldownSec = 18f, abilityDurationSec = 7f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.BARRIER, "Barrera", "Muro protector dorado.", 18f, 7f, 25f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.ENERGY_SHIELD, "Curación", "Recarga escudo protector (+55).", 15f, 5f, 22f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.PLASMA_DOME, "Cúpula Áurea", "Cúpula protectora temporal.", 34f, 7f, 65f),
            baseHp = 110f, baseSpeedMult = 0.96f,
            suitPrimaryColor = 0xFFD99A1E, suitSecondaryColor = 0xFF1F1A10, neonTrimColor = 0xFFFFD84D,
            skinColor = 0xFFC58D64, visorColor = 0xFFFFF08A, hairColor = 0xFF2B2112,
            rarity = SkinRarity.MYTHIC, accessoryTag = "CROWN"
        ),
        CharacterDef(
            id = CharacterId.SHADOW,
            name = "SHADOW HUNTER",
            codename = "Shadow · Noche",
            roleLabel = "Asesino",
            suitDescription = "Cazador de sigilo en negro absoluto con borde azul eléctrico y capucha.",
            activeAbilityName = "Sigilo Total",
            activeAbilityDesc = "Se oculta brevemente y potencia su sprint.",
            passiveAbilityName = "Sombra",
            passiveAbilityDesc = "Pasos más silenciosos y mayor velocidad agachado.",
            abilityCooldownSec = 16f, abilityDurationSec = 5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.CAMOUFLAGE, "Invisibilidad", "Camuflaje temporal 5s.", 16f, 5f, 25f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.DASH, "Impulso", "Desplazamiento rápido.", 8f, 0.35f, 15f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.SHADOW_STRIKE, "Caza Sombría", "Salto energético ofensivo.", 28f, 1.2f, 55f),
            baseHp = 100f, baseSpeedMult = 1.05f,
            suitPrimaryColor = 0xFF16192B, suitSecondaryColor = 0xFF070810, neonTrimColor = 0xFF6366F1,
            skinColor = 0xFFD4A685, visorColor = 0xFF818CF8, hairColor = 0xFF0A0A14,
            rarity = SkinRarity.EPIC, accessoryTag = "HOOD"
        ),
        CharacterDef(
            id = CharacterId.FROST,
            name = "ICE WARRIOR",
            codename = "Frost · Glaciar",
            roleLabel = "Control",
            suitDescription = "Armadura glaciar cian-blanco con cristalización neón y visera fría.",
            activeAbilityName = "Escudo Glacial",
            activeAbilityDesc = "Protección criogénica frontal temporal.",
            passiveAbilityName = "Templado",
            passiveAbilityDesc = "Menor daño en zonas peligrosas.",
            abilityCooldownSec = 17f, abilityDurationSec = 6f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.ENERGY_SHIELD, "Escudo Hielo", "Protección temporal (+55).", 17f, 6f, 24f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SHOCK_PULSE, "Onda Fría", "Empuja a los enemigos cercanos.", 11f, 0.5f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.NEON_STORM, "Ventisca", "Ráfaga energética radial.", 32f, 2.0f, 62f),
            baseHp = 104f, baseSpeedMult = 1.0f,
            suitPrimaryColor = 0xFF0E7490, suitSecondaryColor = 0xFF082F49, neonTrimColor = 0xFF67E8F9,
            skinColor = 0xFFEFCCB6, visorColor = 0xFFA5F3FC, hairColor = 0xFFE2E8F0,
            rarity = SkinRarity.RARE, accessoryTag = "HELMET"
        ),
        CharacterDef(
            id = CharacterId.INFERNO,
            name = "FIRE REAPER",
            codename = "Reaper · Brasa",
            roleLabel = "Asalto",
            suitDescription = "Guerrero obsidiana-fuego con cuernos neón y capa energética.",
            activeAbilityName = "Corte Ígneo",
            activeAbilityDesc = "Ataque de energía a corta distancia.",
            passiveAbilityName = "Furia",
            passiveAbilityDesc = "Pequeña reducción de daño con escudo activo.",
            abilityCooldownSec = 16f, abilityDurationSec = 5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.NEON_SLASH, "Corte Ígneo", "Onda frontal cercana.", 10f, 0.5f, 18f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.TOXIC_CLOUD, "Humo Ígneo", "Nube de control de zona.", 16f, 6f, 24f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.TOXIC_STORM, "Infierno", "Gran tormenta de control.", 33f, 7f, 65f),
            baseHp = 104f, baseSpeedMult = 1.02f,
            suitPrimaryColor = 0xFF7C2D12, suitSecondaryColor = 0xFF1C0A05, neonTrimColor = 0xFFFF6B35,
            skinColor = 0xFFB87F5F, visorColor = 0xFFFFA500, hairColor = 0xFF1C0F0B,
            rarity = SkinRarity.LEGENDARY, accessoryTag = "HORNS"
        ),
        CharacterDef(
            id = CharacterId.PILOT,
            name = "CYBERPILOT",
            codename = "Aero · Órbita",
            roleLabel = "Explorador",
            suitDescription = "Traje de vuelo futurista blanco-azul con gafas luminosas y mochila jet.",
            activeAbilityName = "Dron Radar",
            activeAbilityDesc = "Detecta enemigos cercanos en minimapa.",
            passiveAbilityName = "Planeo",
            passiveAbilityDesc = "Mayor control en descenso de paracaídas.",
            abilityCooldownSec = 15f, abilityDurationSec = 6f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.SCANNER, "Dron Radar", "Escáner táctico 6s.", 15f, 6f, 22f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SHORT_TELEPORT, "Impulso Jet", "Salto corto hacia delante.", 12f, 0.4f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.GHOST_ZONE, "Zona Radar", "Interferencia y rastreo.", 30f, 7f, 60f),
            baseHp = 100f, baseSpeedMult = 1.04f,
            suitPrimaryColor = 0xFF1E3A8A, suitSecondaryColor = 0xFFE2E8F0, neonTrimColor = 0xFF38BDF8,
            skinColor = 0xFFE0B28F, visorColor = 0xFFFFC83D, hairColor = 0xFF334155,
            rarity = SkinRarity.RARE, accessoryTag = "GLASSES"
        ),
        CharacterDef(
            id = CharacterId.LYRA,
            name = "GHOST ASSASSIN",
            codename = "Lyra · Veneno",
            roleLabel = "Control",
            suitDescription = "Asesina acero-esmeralda con máscara sellada y frasco bio-luminiscente.",
            activeAbilityName = "Nube Tóxica",
            activeAbilityDesc = "Crea una nube temporal que ralentiza enemigos.",
            passiveAbilityName = "Resistencia Tóxica",
            passiveAbilityDesc = "Reduce los efectos de zonas peligrosas en 50%.",
            abilityCooldownSec = 18f, abilityDurationSec = 6.5f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.TOXIC_CLOUD, "Nube Tóxica", "Zona que dificulta el paso.", 18f, 6.5f, 26f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SENSOR_TRAP, "Trampa", "Dispositivo de detección.", 12f, 10f, 18f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.TOXIC_STORM, "Toxic Storm", "Tormenta temporal de control.", 34f, 7f, 65f),
            baseHp = 102f, baseSpeedMult = 0.99f,
            suitPrimaryColor = 0xFF14453D, suitSecondaryColor = 0xFF0B2420, neonTrimColor = 0xFF00F5A0,
            skinColor = 0xFFDFB295, visorColor = 0xFF00F5A0, hairColor = 0xFF183028,
            rarity = SkinRarity.EPIC, accessoryTag = "MASK"
        ),
        CharacterDef(
            id = CharacterId.AEGIS,
            name = "ROYAL GUARDIAN",
            codename = "Aegis · Bastión",
            roleLabel = "Defensor",
            suitDescription = "Guardián real púrpura y dorado con capa energética y escudo de plasma.",
            activeAbilityName = "Barrera",
            activeAbilityDesc = "Despliega una barrera energética protectora.",
            passiveAbilityName = "Protección",
            passiveAbilityDesc = "Obtiene +15% mitigación cerca de sus barreras.",
            abilityCooldownSec = 19f, abilityDurationSec = 8f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.BARRIER, "Barrera", "Crea una barrera protectora.", 19f, 8f, 25f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.SHOCK_PULSE, "Pulso", "Empuja enemigos cercanos.", 11f, 0.5f, 20f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.PLASMA_DOME, "Plasma Dome", "Cúpula protectora temporal.", 34f, 7f, 65f),
            baseHp = 110f, baseSpeedMult = 0.96f,
            suitPrimaryColor = 0xFF4C1D95, suitSecondaryColor = 0xFF1E1B4B, neonTrimColor = 0xFFFFC83D,
            skinColor = 0xFF8C5B3E, visorColor = 0xFFFFD54F, hairColor = 0xFF1C1917,
            rarity = SkinRarity.LEGENDARY, accessoryTag = "CAPE"
        ),
        CharacterDef(
            id = CharacterId.VOLT,
            name = "NEON SAMURAI",
            codename = "Volt · Katana",
            roleLabel = "Asalto",
            suitDescription = "Coraza cobalto de placas futuristas con cresta neón y escudo energético.",
            activeAbilityName = "Escudo de Energía",
            activeAbilityDesc = "Protección frontal temporal (+55 escudo).",
            passiveAbilityName = "Resistencia",
            passiveAbilityDesc = "12% menos de daño mientras el escudo está activo.",
            abilityCooldownSec = 17f, abilityDurationSec = 6f,
            primaryAbility = AbilityDef(AbilitySlot.PRIMARY, AbilityKind.ENERGY_SHIELD, "Escudo Energía", "Protección frontal (+55).", 17f, 6f, 25f),
            secondaryAbility = AbilityDef(AbilitySlot.SECONDARY, AbilityKind.NEON_SLASH, "Corte Neón", "Ataque a corta distancia.", 9f, 0.45f, 18f),
            ultimateAbility = AbilityDef(AbilitySlot.ULTIMATE, AbilityKind.NEON_STORM, "Neon Storm", "Ráfaga energética radial.", 32f, 2.0f, 65f),
            baseHp = 104f, baseSpeedMult = 1.0f,
            suitPrimaryColor = 0xFF1D4ED8, suitSecondaryColor = 0xFF0F1E42, neonTrimColor = 0xFF38BDF8,
            skinColor = 0xFFC68F6D, visorColor = 0xFF7DD3FC, hairColor = 0xFF111827,
            rarity = SkinRarity.RARE, accessoryTag = "HELMET"
        )
    )

    fun character(id: CharacterId): CharacterDef =
        characters.firstOrNull { it.id == id } ?: characters.first()

    val weapons: List<WeaponDef> = listOf(
        WeaponDef("pulse_pistol", "VX-9 Pulso", WeaponCategory.PISTOL, 24, 1.6f, 4.2f, 42f, 15, 90, 1.25f, 1.8f, 1.2f, 1, 58f, 0.42f, 0xFF00E5FF),
        WeaponDef("volt_smg", "K-45 Tormenta", WeaponCategory.SMG, 17, 1.45f, 10.5f, 34f, 32, 160, 1.55f, 3.2f, 1.0f, 1, 55f, 0.62f, 0xFF9D4EDD),
        WeaponDef("cyber_ar", "NX-77 Vórtice", WeaponCategory.ASSAULT_RIFLE, 26, 1.7f, 7.4f, 68f, 30, 150, 1.85f, 2.0f, 1.4f, 1, 48f, 0.88f, 0xFF00E5FF),
        WeaponDef("plasma_shotgun", "M-12 Ruptura", WeaponCategory.SHOTGUN, 16, 1.4f, 1.4f, 19f, 6, 36, 2.15f, 7.5f, 3.4f, 6, 60f, 0.82f, 0xFFFF2A85),
        WeaponDef("neon_sniper", "SR-99 Eclipse", WeaponCategory.SNIPER, 88, 2.0f, 0.85f, 110f, 5, 25, 2.4f, 0.35f, 4.2f, 1, 28f, 1.18f, 0xFFFFC83D),
        WeaponDef("rail_nova", "QR-X Pulsar", WeaponCategory.SPECIAL, 42, 1.75f, 2.8f, 78f, 12, 60, 2.05f, 1.0f, 2.1f, 1, 46f, 0.96f, 0xFF00F5A0),
        WeaponDef("neon_katana", "Katana Neón", WeaponCategory.MELEE, 58, 1.3f, 2.2f, 3.8f, 1, 999, 0.4f, 0.0f, 0.0f, 1, 68f, 1.05f, 0xFF00E5FF),
        WeaponDef("emp_grenade", "Granada EMP", WeaponCategory.GRENADE, 78, 1.0f, 0.9f, 24f, 2, 6, 1.2f, 1.5f, 0.5f, 1, 62f, 0.25f, 0xFFFF6B35),
        WeaponDef("aegis_rifle", "Rifle Égida", WeaponCategory.ASSAULT_RIFLE, 31, 1.85f, 8.2f, 76f, 34, 170, 1.55f, 1.55f, 1.05f, 1, 46f, 0.94f, 0xFFFACC15),
        WeaponDef("eclipse_smg", "SMG Eclipse", WeaponCategory.SMG, 21, 1.65f, 11.8f, 40f, 36, 180, 1.35f, 2.4f, 0.85f, 1, 52f, 0.66f, 0xFFFF2A85)
    )

    fun weapon(id: String): WeaponDef =
        weapons.firstOrNull { it.id == id } ?: weapons[2]

    val attachments: List<WeaponAttachment> = listOf(
        WeaponAttachment("scope_red_dot", "Mira Holo x2", AttachmentSlot.SCOPE, spreadMult = 0.78f, rangeBonus = 8f),
        WeaponAttachment("scope_thermal", "Mira Térmica x4", AttachmentSlot.SCOPE, spreadMult = 0.62f, rangeBonus = 18f),
        WeaponAttachment("sup_stealth", "Silenciador Neón", AttachmentSlot.SUPPRESSOR, recoilMult = 0.84f, rangeBonus = 4f),
        WeaponAttachment("mag_ext", "Cargador Extendido", AttachmentSlot.MAGAZINE, magBonus = 8),
        WeaponAttachment("grip_tac", "Empuñadura Táctica", AttachmentSlot.GRIP, spreadMult = 0.82f, recoilMult = 0.78f),
        WeaponAttachment("stock_pro", "Culata Carbono", AttachmentSlot.STOCK, recoilMult = 0.75f, spreadMult = 0.9f)
    )

    fun attachment(id: String): WeaponAttachment? = attachments.firstOrNull { it.id == id }

    fun applyAttachments(base: WeaponDef, equippedIds: List<String>): WeaponDef {
        val list = equippedIds.mapNotNull { attachment(it) }
        if (list.isEmpty()) return base
        var dmg = base.damage
        var spread = base.spreadDeg
        var range = base.range
        var mag = base.magSize
        var recoil = base.recoilDeg
        for (a in list) {
            dmg += a.damageBonus
            spread *= a.spreadMult
            range += a.rangeBonus
            mag += a.magBonus
            recoil *= a.recoilMult
        }
        return base.copy(
            damage = dmg,
            spreadDeg = spread.coerceAtLeast(0.15f),
            range = range,
            magSize = mag.coerceAtLeast(base.magSize),
            recoilDeg = recoil.coerceAtLeast(0.2f)
        )
    }

    val gliders: List<GliderDef> = listOf(
        GliderDef("glider_cyber", "Ala Cian Base", SkinRarity.COMMON, 0xFF14213D, 0xFF00E5FF),
        GliderDef("glider_violet", "Delta Violeta", SkinRarity.EPIC, 0xFF3E1868, 0xFFC084FC),
        GliderDef("glider_nova", "Ala Nova", SkinRarity.LEGENDARY, 0xFF31105A, 0xFFA855F7),
        GliderDef("glider_gold", "Planeador Áureo", SkinRarity.LEGENDARY, 0xFF785109, 0xFFFFC83D),
        GliderDef("glider_flame", "Alas de Fénix", SkinRarity.MYTHIC, 0xFF7C2D12, 0xFFFF6B35)
    )

    fun glider(id: String): GliderDef = gliders.firstOrNull { it.id == id } ?: gliders.first()

    const val DEFAULT_SKIN_ID: String = "kael_ronin"
    val VALID_SKIN_IDS: Set<String> = setOf(
        "kael_ronin",
        "nova_valkyrie",
        "lyra_archmage",
        "shade_demon",
        "kira",
        "nova",
        "kira_demonio"
    )

    fun normalizeSkinId(id: String?): String =
        id?.takeIf { it in VALID_SKIN_IDS } ?: DEFAULT_SKIN_ID

    fun normalizeOwnedSkins(raw: List<String>): List<String> =
        (listOf(DEFAULT_SKIN_ID) + raw.filter { it in VALID_SKIN_IDS }).distinct()

    val skins: List<SkinDef> = listOf(
        SkinDef(
            "kael_ronin", "Kael_Ronin", SkinRarity.COMMON, 0xFF1A171C, 0xFF0E0C10, 0xFFFFB020,
            "Modelo 3D base oficial incluido gratis para todos los jugadores.",
            accessoryTag = "CF_KUROHA", hairColor = 0xFF1C1822, visorColor = 0xFFFFB020,
            auraColor = 0xFFFF9800, detailTag = "Modelo 3D GLB · Gratis"
        ),
        SkinDef(
            "nova_valkyrie", "Nova_Valkyrie", SkinRarity.LEGENDARY, 0xFF1D4E9E, 0xFF14213D, 0xFF00F6FF,
            "Valquiria cibernética 3D con armadura celeste, visor LED y halo cian.",
            accessoryTag = "CF_AETHERIS", hairColor = 0xFFECEFF4, visorColor = 0xFF00F6FF,
            auraColor = 0xFF00E5FF, energyWings = true, detailTag = "Modelo 3D GLB · Tienda y Pase"
        ),
        SkinDef(
            "lyra_archmage", "Lyra_Archmage", SkinRarity.EPIC, 0xFF3E2A68, 0xFF1D1530, 0xFFE879F9,
            "Archimaga astral 3D con atuendo crema-violeta, corona y báculo.",
            accessoryTag = "CF_LUMINA", hairColor = 0xFFF5E6C4, visorColor = 0xFF7FFFD4,
            auraColor = 0xFFD946EF, detailTag = "Modelo 3D GLB · Tienda y Pase"
        ),
        SkinDef(
            "shade_demon", "Shade_Demon", SkinRarity.MYTHIC, 0xFF361224, 0xFF120810, 0xFFFF2A55,
            "Dama demonio 3D con cuernos carmesí, vestido gótico y capa oscura.",
            accessoryTag = "CF_LILITHX", hairColor = 0xFF3B1554, visorColor = 0xFFFF2A55,
            auraColor = 0xFFFF2A55, energyWings = true, detailTag = "Modelo 3D GLB · Tienda y Pase"
        ),
        SkinDef(
            "kira", "Kira", SkinRarity.EPIC, 0xFF1F2937, 0xFF0F172A, 0xFF38BDF8,
            "Operadora táctica 3D (kira.glb) con animaciones idle_afk, AFK_bajo, walk, run y slide.",
            accessoryTag = "GLB_KIRA", hairColor = 0xFF0F172A, visorColor = 0xFF38BDF8,
            auraColor = 0xFF38BDF8, detailTag = "Modelo 3D GLB · Personajes"
        ),
        SkinDef(
            "nova", "Nova", SkinRarity.LEGENDARY, 0xFF16324F, 0xFF0B1829, 0xFF00E5FF,
            "Combatiente futurista 3D (nova.glb) con animaciones idle_afk, walk, run y slide.",
            accessoryTag = "GLB_NOVA", hairColor = 0xFFE2E8F0, visorColor = 0xFF00E5FF,
            auraColor = 0xFF00E5FF, detailTag = "Modelo 3D GLB · Personajes"
        ),
        SkinDef(
            "kira_demonio", "Kira Demonio", SkinRarity.MYTHIC, 0xFF3B0A1E, 0xFF14060E, 0xFFFF2A55,
            "Variante demoníaca 3D (kira-demonio.glb) con animaciones idle_afk, AFK_bajo, walk, run y slide.",
            accessoryTag = "GLB_KIRA_DEMONIO", hairColor = 0xFF2B0B24, visorColor = 0xFFFF2A55,
            auraColor = 0xFFFF2A55, energyWings = true, detailTag = "Modelo 3D GLB · Personajes"
        )
    )

    val skinsCatalog: List<Pair<String, String>> = skins.map { it.id to it.name }

    fun skin(id: String): SkinDef = skins.firstOrNull { it.id == id } ?: skins.first()

    val emotesCatalog: List<Pair<String, String>> = listOf(
        "wave_neon" to "Saludo Neón",
        "victory_blade" to "Pose Victoria",
        "cyber_flex" to "Pulso Táctico",
        "creator_crown" to "Saludo Creador",
        "shadow_bow" to "Reverencia Ninja"
    )

    val accessoriesCatalog: List<Pair<String, String>> = listOf(
        "pack_basic" to "Mochila Táctica Base",
        "pack_holo" to "Mochila Holo-Wing",
        "pack_react" to "Mochila Reactor Cian",
        "visor_neon" to "Visor Neo-Optic",
        "fx_rain_aura" to "Aura Lluvia Eléctrica"
    )

    const val BATTLE_PASS_XP_PER_LEVEL: Long = 1500L

    fun battlePassTier(level: Int): BattlePassTier {
        val safeLvl = level.coerceIn(1, 50)
        val xpReq = safeLvl * BATTLE_PASS_XP_PER_LEVEL

        var fLabel = "${100 + safeLvl * 10} Monedas"
        var fCoins = (100 + safeLvl * 10).toLong()
        var fDiamonds = 0L
        var fSkinId: String? = null

        when (safeLvl) {
            5 -> { fLabel = "Skin Nova_Valkyrie"; fCoins = 0L; fDiamonds = 0L; fSkinId = "nova_valkyrie" }
            10 -> { fLabel = "500 Monedas"; fCoins = 500L; fDiamonds = 0L }
            15 -> { fLabel = "25 Diamantes"; fCoins = 0L; fDiamonds = 25L }
            20 -> { fLabel = "50 Diamantes"; fCoins = 0L; fDiamonds = 50L }
            25 -> { fLabel = "35 Diamantes"; fCoins = 0L; fDiamonds = 35L }
            30 -> { fLabel = "600 Monedas"; fCoins = 600L; fDiamonds = 0L }
            35 -> { fLabel = "45 Diamantes"; fCoins = 0L; fDiamonds = 45L }
            40 -> { fLabel = "800 Monedas"; fCoins = 800L; fDiamonds = 0L }
            45 -> { fLabel = "60 Diamantes"; fCoins = 0L; fDiamonds = 60L }
            50 -> { fLabel = "100 Diamantes"; fCoins = 0L; fDiamonds = 100L }
            else -> {
                if (safeLvl % 4 == 0) {
                    val c = (200 + safeLvl * 15).toLong()
                    fLabel = "$c Monedas"
                    fCoins = c
                }
            }
        }

        var pLabel = "${15 + (safeLvl / 2)} Diamantes"
        var pCoins = 0L
        var pDiamonds = (15 + (safeLvl / 2)).toLong()
        var pSkinId: String? = null
        var pGliderId: String? = null
        var pEmoteId: String? = null

        when (safeLvl) {
            1 -> { pLabel = "Planeador Delta Violeta"; pCoins = 0L; pDiamonds = 0L; pGliderId = "glider_violet" }
            5 -> { pLabel = "Skin Lyra_Archmage"; pCoins = 0L; pDiamonds = 0L; pSkinId = "lyra_archmage" }
            10 -> { pLabel = "Emote Pose Victoria"; pCoins = 0L; pDiamonds = 0L; pEmoteId = "victory_blade" }
            15 -> { pLabel = "Planeador Áureo"; pCoins = 0L; pDiamonds = 0L; pGliderId = "glider_gold" }
            20 -> { pLabel = "Skin Shade_Demon"; pCoins = 0L; pDiamonds = 0L; pSkinId = "shade_demon" }
            25 -> { pLabel = "60 Diamantes"; pCoins = 0L; pDiamonds = 60L }
            30 -> { pLabel = "80 Diamantes"; pCoins = 0L; pDiamonds = 80L }
            35 -> { pLabel = "100 Diamantes"; pCoins = 0L; pDiamonds = 100L }
            40 -> { pLabel = "120 Diamantes"; pCoins = 0L; pDiamonds = 120L }
            45 -> { pLabel = "150 Diamantes"; pCoins = 0L; pDiamonds = 150L }
            50 -> { pLabel = "250 Diamantes"; pCoins = 0L; pDiamonds = 250L }
            else -> {
                if (safeLvl % 3 == 0) {
                    val c = (300 + safeLvl * 20).toLong()
                    pLabel = "$c Monedas"
                    pCoins = c
                    pDiamonds = 0L
                }
            }
        }

        return BattlePassTier(
            level = safeLvl,
            xpRequired = xpReq,
            freeLabel = fLabel,
            freeCoins = fCoins,
            freeDiamonds = fDiamonds,
            freeSkinId = fSkinId,
            premiumLabel = pLabel,
            premiumCoins = pCoins,
            premiumDiamonds = pDiamonds,
            premiumSkinId = pSkinId,
            premiumGliderId = pGliderId,
            premiumEmoteId = pEmoteId
        )
    }

    val battlePassTiers: List<BattlePassTier> = (1..20).map { battlePassTier(it) }

    val achievements: List<AchievementDef>
        get() = EvolutionCatalog.achievements60

    val defaultShopItems: List<ShopItem> = listOf(
        ShopItem("shop_nova_valkyrie", "Nova_Valkyrie", "Valquiria cibernética 3D con armadura celeste y halo cian.", ShopCategory.SKIN.id, SkinRarity.LEGENDARY.name, "nova_valkyrie", "skin", 4500L, 390L, true, 0L),
        ShopItem("shop_lyra_archmage", "Lyra_Archmage", "Archimaga astral 3D con corona y báculo.", ShopCategory.SKIN.id, SkinRarity.EPIC.name, "lyra_archmage", "skin", 3200L, 260L, true, 0L),
        ShopItem("shop_shade_demon", "Shade_Demon", "Dama demonio 3D con cuernos carmesí y capa oscura.", ShopCategory.SKIN.id, SkinRarity.MYTHIC.name, "shade_demon", "skin", 0L, 590L, true, 0L),
        ShopItem("shop_glider_gold", "Planeador Áureo", "Planeador legendario de descenso BR.", ShopCategory.GLIDER.id, SkinRarity.LEGENDARY.name, "glider_gold", "glider", 3000L, 220L, true, 0L),
        ShopItem("shop_glider_flame", "Alas de Fénix", "Planeador mítico de fuego.", ShopCategory.GLIDER.id, SkinRarity.MYTHIC.name, "glider_flame", "glider", 0L, 420L, true, 0L),
        ShopItem("shop_rail_nova", "QR-X Pulsar", "Arma especial de energía.", ShopCategory.WEAPON.id, SkinRarity.EPIC.name, "rail_nova", "weapon", 2600L, 180L, true, 0L),
        ShopItem("shop_pack_holo", "Mochila Holo-Wing", "Accesorio dorsal luminoso.", ShopCategory.BACKPACK.id, SkinRarity.RARE.name, "pack_holo", "backpack", 1400L, 90L, true, 0L),
        ShopItem("shop_emote_victory", "Pose Victoria", "Emote de celebración 3D.", ShopCategory.EMOTE.id, SkinRarity.RARE.name, "victory_blade", "emote", 1200L, 80L, true, 0L),
        ShopItem("shop_pet_drone", "Dron Holo-X", "Mascota orbital de reconocimiento con giroscopio.", ShopCategory.PET.id, SkinRarity.RARE.name, "pet_drone", "pet", 1500L, 95L, true, 0L),
        ShopItem("shop_pet_oni", "Oni Chibi", "Mascota espíritual mecha-oni con cuernos dorados.", ShopCategory.PET.id, SkinRarity.EPIC.name, "pet_oni", "pet", 2400L, 160L, true, 0L),
        ShopItem("shop_pet_wolf", "Lobo Cyber", "Centinela nocturno violeta eléctrico.", ShopCategory.PET.id, SkinRarity.LEGENDARY.name, "pet_wolf", "pet", 3800L, 320L, true, 0L)
    )

    val defaultMissions: List<SeasonMission> = listOf(
        SeasonMission("m_d1", "Despliegue Diario", "Completa 1 partida de Battle Royale.", 0, 1, 150L, 5L, true, xpReward = 120L),
        SeasonMission("m_d2", "Puntería Precisa", "Logra 5 eliminaciones en combate.", 0, 5, 180L, 5L, true, xpReward = 140L),
        SeasonMission("m_w1", "Dominio de Héroe", "Usa habilidades especiales 10 veces.", 0, 10, 350L, 10L, false, xpReward = 220L),
        SeasonMission("m_w2", "Maestro del Botín", "Juega 3 mapas distintos.", 0, 3, 300L, 10L, false, xpReward = 200L),
        SeasonMission("m_p1", "Pase Premium · Leyenda BR", "Gana 2 partidas Battle Royale.", 0, 2, 700L, 25L, false, isPremiumPass = true, xpReward = 350L)
    )

    val offensiveWords: Set<String> = setOf(
        "admin", "owner", "moderador", "puto", "puta", "mierda", "pendejo", "idiot", "nazi", "hack", "cheat"
    )

    val futureModules: List<FutureModule> = listOf(
        FutureModule("Multijugador Online entre Dispositivos", "Las partidas Battle Royale, Dúo y Escuadrón corren ahora contra IA local equilibrada. El PvP real en línea requiere servidores dedicados / WebSocket relay."),
        FutureModule("Compras con Dinero Real", "La tienda interna usa monedas y diamantes reales validados en Firestore; dinero real requiere Google Play Billing.")
    )
}

enum class WeaponCategory(val label: String) {
    PISTOL("Pistola"),
    SMG("Subfusil"),
    ASSAULT_RIFLE("Rifle"),
    SHOTGUN("Escopeta"),
    SNIPER("Francotirador"),
    SPECIAL("Especial"),
    MELEE("Cuerpo"),
    GRENADE("Granada")
}

@Immutable
data class WeaponDef(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Int,
    val headshotMultiplier: Float,
    val fireRateRps: Float,
    val range: Float,
    val magSize: Int,
    val reserveAmmo: Int,
    val reloadSec: Float,
    val spreadDeg: Float,
    val recoilDeg: Float,
    val pellets: Int,
    val adsFov: Float,
    val modelLength: Float,
    val accentColor: Long
)

enum class MapId(val label: String, val subtitle: String, val isBattleRoyaleMap: Boolean = true) {
    NEON_CITY("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    BLACK_FACTORY("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    CYBER_PORT("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    DESERT("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    NEON_FOREST("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    MILITARY_BASE("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true),
    CYBER_ARENA("Isla Bermuda", "Isla tropical con Peak, Ciudad, Puerto, Playa y Puentes.", true)
}

enum class GameMode(val label: String, val shortLabel: String, val roundsToWin: Int, val isBattleRoyale: Boolean = false) {
    BATTLE_ROYALE("BATTLE ROYALE", "BATTLE ROYALE", 1, true),
    CLASSIC("CLÁSICO", "CLÁSICO", 1, true),
    DUEL_1V1("DUEL 1 VS 1", "1 VS 1", 3, false),
    DUEL_2V2("DUEL 2 VS 2", "2 VS 2", 3, false),
    TRAINING("ENTRENAMIENTO", "ENTRENAMIENTO", 99, false),
    CUSTOM("PERSONALIZADO", "PERSONALIZADO", 1, true)
}

enum class GraphicsQuality(val label: String) {
    LOW("Bajo"),
    MEDIUM("Medio"),
    HIGH("Alto"),
    ULTRA("Ultra")
}

@Immutable
data class ControlConfig(
    val joystickScale: Float = 1f,
    val joystickOffsetX: Float = 0f,
    val joystickOffsetY: Float = 0f,
    val buttonsScale: Float = 1f,
    val buttonsOffsetX: Float = 0f,
    val buttonsOffsetY: Float = 0f,
    val horizontalSensitivity: Float = 1.0f,
    val verticalSensitivity: Float = 0.85f,
    val cameraDistance: Float = 3.85f,
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.48f,
    val sfxVolume: Float = 0.90f,
    val lobbyMusicTrack: LobbyMusicTrack = LobbyMusicTrack.CYBERPUNK,
    val showFps: Boolean = true,
    val fpsCap: Int = 60,
    val shadowsEnabled: Boolean = false,
    val textureQuality: Int = 2,
    val aimAssistEnabled: Boolean = true,
    val aimAssistLevel: AimAssistLevel = AimAssistLevel.MEDIUM,
    val botDifficulty: BotDifficulty = BotDifficulty.EASY,
    val brTeamSize: BrTeamSize = BrTeamSize.SOLO,
    val brAutoLoot: Boolean = true
)

@Immutable
data class MatchResult(
    val mode: GameMode,
    val mapId: MapId,
    val victory: Boolean,
    val kills: Int,
    val deaths: Int,
    val damage: Int,
    val shotsFired: Int,
    val shotsHit: Int,
    val roundsWon: Int,
    val roundsLost: Int,
    val durationSec: Int,
    val botDifficulty: BotDifficulty = BotDifficulty.EASY,
    val placement: Int = 1,
    val totalPlayers: Int = 2,
    val xpEarned: Long = 100L,
    val rpDelta: Long = 0L,
    val coinsEarned: Long = 0L,
    val weaponKills: Map<String, Int> = emptyMap(),
    val characterIdUsed: CharacterId = CharacterId.KAIRO,
    val replayEvents: List<ReplayEventRecord> = emptyList()
) {
    val accuracyPct: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit.toFloat() / shotsFired) * 100f).toInt().coerceIn(0, 100)
}

@Immutable
data class FutureModule(
    val title: String,
    val description: String
)
