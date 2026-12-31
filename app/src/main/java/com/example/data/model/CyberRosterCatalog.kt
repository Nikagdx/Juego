package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * Unified 20-character anime roster catalog prepared for CYBERCLUB.
 *
 * Honesty invariant:
 * - Only the 4 models backed by real `.glb` assets (`Kael_Ronin.glb`, `Nova_Valkyrie.glb`,
 *   `Lyra_Archmage.glb`, `Shade_Demon.glb`) set [glbAvailable] = true.
 * - Miku, Ryo, and the other 14 original anime slots set [glbAvailable] = false and keep
 *   their authentic `.glb` asset filename documented as pending. No fake/empty GLB files exist.
 */
@Immutable
data class CharacterRosterSlot(
    val slotId: String,
    val displayName: String,
    val codename: String,
    val rarity: SkinRarity,
    val roleLabel: String,
    val description: String,
    val appearanceNote: String,
    val characterId: CharacterId,
    val skinId: String,
    val accentColorHex: Long,
    val secondaryColorHex: Long,
    val glbAvailable: Boolean,
    val pendingGlbFileName: String? = null,
    val portraitResName: String? = null
) {
    val rarityLabel: String get() = rarity.label.uppercase()
    val isOriginalGlb: Boolean get() = glbAvailable
    val playableWithBaseGlb: Boolean get() = true
    val baseGlbFileName: String
        get() = when (skinId) {
            "kael_ronin" -> "Kael_Ronin.glb"
            "nova_valkyrie" -> "Nova_Valkyrie.glb"
            "lyra_archmage" -> "Lyra_Archmage.glb"
            "shade_demon" -> "Shade_Demon.glb"
            else -> "Kael_Ronin.glb"
        }
}

object CyberRosterCatalog {

    val raritySortOrder: Map<SkinRarity, Int> = mapOf(
        SkinRarity.MYTHIC to 0,
        SkinRarity.LEGENDARY to 1,
        SkinRarity.EPIC to 2,
        SkinRarity.RARE to 3,
        SkinRarity.COMMON to 4
    )

    val allTwenty: List<CharacterRosterSlot> = listOf(
        // === 4 MODELOS GLB REALES DISPONIBLES (CC0 1.0) ===
        CharacterRosterSlot(
            slotId = "vex_titan",
            displayName = "Vex Titan",
            codename = "LYRA_ARCHMAGE",
            rarity = SkinRarity.MYTHIC,
            roleLabel = "Soporte",
            description = "Control de zona y defensa blindada para escuadras tácticas.",
            appearanceNote = "Modelo GLB real: Lyra_Archmage.glb",
            characterId = CharacterId.LUMINA,
            skinId = "lyra_archmage",
            accentColorHex = 0xFF00E5FF,
            secondaryColorHex = 0xFF1E3A5F,
            glbAvailable = true
        ),
        CharacterRosterSlot(
            slotId = "nyx_drone",
            displayName = "Nyx Drone",
            codename = "SHADE_DEMON",
            rarity = SkinRarity.MYTHIC,
            roleLabel = "Sigilo",
            description = "Operadora de drones y emboscadas rápidas en corto alcance.",
            appearanceNote = "Modelo GLB real: Shade_Demon.glb",
            characterId = CharacterId.LILITHX,
            skinId = "shade_demon",
            accentColorHex = 0xFFEC4899,
            secondaryColorHex = 0xFF2D1236,
            glbAvailable = true
        ),
        CharacterRosterSlot(
            slotId = "kami",
            displayName = "Kami",
            codename = "NOVA_VALKYRIE",
            rarity = SkinRarity.LEGENDARY,
            roleLabel = "Recon",
            description = "Valkiria táctica especializada en movilidad vertical y escaneo.",
            appearanceNote = "Modelo GLB real: Nova_Valkyrie.glb",
            characterId = CharacterId.AETHERIS,
            skinId = "nova_valkyrie",
            accentColorHex = 0xFFFACC15,
            secondaryColorHex = 0xFF1B3554,
            glbAvailable = true
        ),
        CharacterRosterSlot(
            slotId = "ryu",
            displayName = "Ryu",
            codename = "KAEL_RONIN",
            rarity = SkinRarity.EPIC,
            roleLabel = "Asalto",
            description = "Duelista cibernético ágil con enfoque en flanqueo y precisión.",
            appearanceNote = "Modelo GLB real: Kael_Ronin.glb",
            characterId = CharacterId.KUROHA,
            skinId = "kael_ronin",
            accentColorHex = 0xFFA855F7,
            secondaryColorHex = 0xFF1A1B2E,
            glbAvailable = true
        ),

        // === MIKU Y RYO — DISEÑO FIJO (GLB REAL PENDIENTE) ===
        CharacterRosterSlot(
            slotId = "miku",
            displayName = "Miku",
            codename = "PULSE_IDOL",
            rarity = SkinRarity.MYTHIC,
            roleLabel = "Soporte",
            description = "Ícono musical futurista con pulso de escaneo sónico.",
            appearanceNote = "Cabello turquesa largo en dos coletas, atuendo de referencia y tenis negros, blancos y turquesa.",
            characterId = CharacterId.LUMINA,
            skinId = "lyra_archmage",
            accentColorHex = 0xFF22D3EE,
            secondaryColorHex = 0xFF0E293B,
            glbAvailable = false,
            pendingGlbFileName = "Miku.glb",
            portraitResName = "cyberclub_app_icon_1798649688161"
        ),
        CharacterRosterSlot(
            slotId = "ryo",
            displayName = "Ryo",
            codename = "COBALT_STRIKER",
            rarity = SkinRarity.LEGENDARY,
            roleLabel = "Táctico",
            description = "Estratega serena con puntería quirúrgica y control de ritmo.",
            appearanceNote = "Cabello azul corto, camisa clara con lazo, chaqueta oscura amplia, falda azul marino y tenis blancos/grises/azules.",
            characterId = CharacterId.AETHERIS,
            skinId = "nova_valkyrie",
            accentColorHex = 0xFF3B82F6,
            secondaryColorHex = 0xFF142038,
            glbAvailable = false,
            pendingGlbFileName = "Ryo.glb"
        ),

        // === 14 PERSONAJES ANIME ORIGINALES ADICIONALES (GLB PENDIENTE) ===
        CharacterRosterSlot(
            slotId = "sora_blade",
            displayName = "Sora",
            codename = "SKY_RONIN",
            rarity = SkinRarity.LEGENDARY,
            roleLabel = "Espadachín",
            description = "Acróbata aérea con bufanda fotónica y golpes rápidos.",
            appearanceNote = "Cabello platino corto en puntas, gabardina celeste con detalles dorados y botas ligeras.",
            characterId = CharacterId.KUROHA,
            skinId = "kael_ronin",
            accentColorHex = 0xFF38BDF8,
            secondaryColorHex = 0xFF152238,
            glbAvailable = false,
            pendingGlbFileName = "Sora.glb"
        ),
        CharacterRosterSlot(
            slotId = "akane_flare",
            displayName = "Akane",
            codename = "PYRO_VANGUARD",
            rarity = SkinRarity.LEGENDARY,
            roleLabel = "Asalto",
            description = "Vanguardia ofensiva que lidera incursiones con ráfagas térmicas.",
            appearanceNote = "Coleta alta carmesí, chaqueta bomber negra con paneles naranjas y guantes tácticos.",
            characterId = CharacterId.INFERNO,
            skinId = "shade_demon",
            accentColorHex = 0xFFFB7185,
            secondaryColorHex = 0xFF35131B,
            glbAvailable = false,
            pendingGlbFileName = "Akane.glb"
        ),
        CharacterRosterSlot(
            slotId = "hikari_prism",
            displayName = "Hikari",
            codename = "PRISM_ANGEL",
            rarity = SkinRarity.MYTHIC,
            roleLabel = "Soporte",
            description = "Proyectora holográfica que refuerza escudos de equipo.",
            appearanceNote = "Cabello lila nacarado, diadema prisma, vestido urbano blanco-violeta y botines translúcidos.",
            characterId = CharacterId.LUMINA,
            skinId = "lyra_archmage",
            accentColorHex = 0xFFD946EF,
            secondaryColorHex = 0xFF281337,
            glbAvailable = false,
            pendingGlbFileName = "Hikari.glb"
        ),
        CharacterRosterSlot(
            slotId = "kuro_fang",
            displayName = "Kuro",
            codename = "NIGHT_HOUND",
            rarity = SkinRarity.EPIC,
            roleLabel = "Asesino",
            description = "Infiltrador nocturno especialista en flanqueos silenciosos.",
            appearanceNote = "Cabello azabache con mechón plateado, mascarilla urbana y parka con costuras verde neón.",
            characterId = CharacterId.KAIRO,
            skinId = "kael_ronin",
            accentColorHex = 0xFF10B981,
            secondaryColorHex = 0xFF0E2620,
            glbAvailable = false,
            pendingGlbFileName = "Kuro.glb"
        ),
        CharacterRosterSlot(
            slotId = "mei_circuit",
            displayName = "Mei",
            codename = "BYTE_ENGINEER",
            rarity = SkinRarity.EPIC,
            roleLabel = "Explorador",
            description = "Ingeniera de microdrones capaz de marcar objetivos cercanos.",
            appearanceNote = "Dos moños oscuros con broches amarillos, gafas sobre la frente y peto técnico grafito.",
            characterId = CharacterId.NOVA,
            skinId = "nova_valkyrie",
            accentColorHex = 0xFFF59E0B,
            secondaryColorHex = 0xFF2D2210,
            glbAvailable = false,
            pendingGlbFileName = "Mei.glb"
        ),
        CharacterRosterSlot(
            slotId = "ren_frost",
            displayName = "Ren",
            codename = "ZERO_FROST",
            rarity = SkinRarity.EPIC,
            roleLabel = "Tirador",
            description = "Francotirador glacial que controla líneas largas de visión.",
            appearanceNote = "Cabello hielo despeinado, abrigo largo blanco-azul y visor monopieza cian.",
            characterId = CharacterId.FROST,
            skinId = "nova_valkyrie",
            accentColorHex = 0xFF67E8F9,
            secondaryColorHex = 0xFF112C3A,
            glbAvailable = false,
            pendingGlbFileName = "Ren.glb"
        ),
        CharacterRosterSlot(
            slotId = "yuna_echo",
            displayName = "Yuna",
            codename = "ECHO_DANCER",
            rarity = SkinRarity.EPIC,
            roleLabel = "Recon",
            description = "Movilidad hipersónica y reposicionamiento tras cada combate.",
            appearanceNote = "Bob corto lavanda, top urbano con cintas holográficas y tenis de plataforma morados.",
            characterId = CharacterId.NOVA,
            skinId = "lyra_archmage",
            accentColorHex = 0xFFC084FC,
            secondaryColorHex = 0xFF23163B,
            glbAvailable = false,
            pendingGlbFileName = "Yuna.glb"
        ),
        CharacterRosterSlot(
            slotId = "daiki_bolt",
            displayName = "Daiki",
            codename = "ARC_RUNNER",
            rarity = SkinRarity.RARE,
            roleLabel = "Asalto",
            description = "Velocista urbano impulsado por bobinas de energía lateral.",
            appearanceNote = "Cabello castaño spiky, chaleco deportivo amarillo-negro y auriculares de cuello.",
            characterId = CharacterId.VOLT,
            skinId = "kael_ronin",
            accentColorHex = 0xFFEAB308,
            secondaryColorHex = 0xFF2A240B,
            glbAvailable = false,
            pendingGlbFileName = "Daiki.glb"
        ),
        CharacterRosterSlot(
            slotId = "nina_coral",
            displayName = "Nina",
            codename = "REEF_MEDIC",
            rarity = SkinRarity.RARE,
            roleLabel = "Soporte",
            description = "Especialista de campo enfocada en supervivencia de equipo.",
            appearanceNote = "Cabello coral ondulado, boina blanca táctica y mochila médica compacta.",
            characterId = CharacterId.AEGIS,
            skinId = "nova_valkyrie",
            accentColorHex = 0xFFFB923C,
            secondaryColorHex = 0xFF321D12,
            glbAvailable = false,
            pendingGlbFileName = "Nina.glb"
        ),
        CharacterRosterSlot(
            slotId = "toma_steel",
            displayName = "Toma",
            codename = "IRON_WARDEN",
            rarity = SkinRarity.RARE,
            roleLabel = "Defensor",
            description = "Bloquea accesos estrechos con armadura modular pesada.",
            appearanceNote = "Peinado corto ceniza, hombreras blindadas gris acero y visor ámbar.",
            characterId = CharacterId.SOLAR,
            skinId = "shade_demon",
            accentColorHex = 0xFF94A3B8,
            secondaryColorHex = 0xFF1E2630,
            glbAvailable = false,
            pendingGlbFileName = "Toma.glb"
        ),
        CharacterRosterSlot(
            slotId = "haru_leaf",
            displayName = "Haru",
            codename = "JADE_SCOUT",
            rarity = SkinRarity.RARE,
            roleLabel = "Explorador",
            description = "Rastreador ágil de terrenos abiertos y bosques densos.",
            appearanceNote = "Cabello verde oliva con bandana, capa corta ligera y botas de sendero.",
            characterId = CharacterId.LYRA,
            skinId = "lyra_archmage",
            accentColorHex = 0xFF4ADE80,
            secondaryColorHex = 0xFF102A1B,
            glbAvailable = false,
            pendingGlbFileName = "Haru.glb"
        ),
        CharacterRosterSlot(
            slotId = "kira_velvet",
            displayName = "Kira",
            codename = "VELVET_SNIPER",
            rarity = SkinRarity.RARE,
            roleLabel = "Tirador",
            description = "Tiradora calmada que castiga desde posiciones elevadas.",
            appearanceNote = "Cabello borgoña largo lacio, cuello alto negro y guantelete de mira.",
            characterId = CharacterId.SHADOW,
            skinId = "shade_demon",
            accentColorHex = 0xFFF43F5E,
            secondaryColorHex = 0xFF2E121B,
            glbAvailable = false,
            pendingGlbFileName = "Kira.glb"
        ),
        CharacterRosterSlot(
            slotId = "shin_metro",
            displayName = "Shin",
            codename = "METRO_CADET",
            rarity = SkinRarity.COMMON,
            roleLabel = "Táctico",
            description = "Cadete versátil equilibrado para combate cercano y medio.",
            appearanceNote = "Cabello negro lacio, chaqueta escolar urbana gris-azul y tenis discretos.",
            characterId = CharacterId.BLITZ,
            skinId = "kael_ronin",
            accentColorHex = 0xFF60A5FA,
            secondaryColorHex = 0xFF182233,
            glbAvailable = false,
            pendingGlbFileName = "Shin.glb"
        ),
        CharacterRosterSlot(
            slotId = "lina_spark",
            displayName = "Lina",
            codename = "STREET_SPARK",
            rarity = SkinRarity.COMMON,
            roleLabel = "Asalto",
            description = "Recluta enérgica con recarga ágil y gran movilidad.",
            appearanceNote = "Media coleta castaña clara, sudadera corta blanca-turquesa y sneakers deportivos.",
            characterId = CharacterId.PILOT,
            skinId = "shade_demon",
            accentColorHex = 0xFF2DD4BF,
            secondaryColorHex = 0xFF122C2A,
            glbAvailable = false,
            pendingGlbFileName = "Lina.glb"
        )
    )

    val sortedByRarity: List<CharacterRosterSlot> = allTwenty.sortedWith(
        compareBy<CharacterRosterSlot> { raritySortOrder[it.rarity] ?: 99 }
            .thenByDescending { it.glbAvailable }
            .thenBy { it.displayName }
    )

    val availableGlbOnly: List<CharacterRosterSlot> = sortedByRarity.filter { it.glbAvailable }
}
