package com.example.game

import androidx.compose.runtime.Immutable
import com.google.android.filament.Colors
import com.google.android.filament.MaterialInstance
import io.github.sceneview.node.ModelNode

/**
 * Runtime Filament visual style built on top of one of the 4 authentic CC0 1.0 GLB rigs
 * (`Kael_Ronin.glb`, `Nova_Valkyrie.glb`, `Lyra_Archmage.glb`, `Shade_Demon.glb`).
 *
 * Allows all 20 CYBERCLUB roster characters to be genuinely rendered, animated (all 11 real
 * skeletal clips), inspected 360°, and equipped with distinct colors, neon emissive accents,
 * toggled 3D accessories, and subtle height/build proportions — without creating fake GLBs.
 */
@Immutable
data class CharacterVisualStyle(
    val styleId: String,
    val baseModel: GlbHeroModel,
    val isOriginalBase: Boolean,
    val hairTintHex: Long? = null,
    val topsTintHex: Long? = null,
    val bottomsTintHex: Long? = null,
    val shoesTintHex: Long? = null,
    val eyeTintHex: Long? = null,
    val accessoryColorHex: Long? = null,
    val neonColorHex: Long? = null,
    val neonIntensity: Float = 1.25f,
    val hiddenAccessories: Set<String> = emptySet(),
    val scaleYMultiplier: Float = 1.0f,
    val scaleXZMultiplier: Float = 1.0f
)

object CharacterVariantStyles {

    val allBySlotId: Map<String, CharacterVisualStyle> = listOf(
        // === 4 BASE ORIGINALES (texturas originales intactas) ===
        CharacterVisualStyle(
            styleId = "vex_titan",
            baseModel = GlbHeroModel.LYRA_ARCHMAGE,
            isOriginalBase = true
        ),
        CharacterVisualStyle(
            styleId = "nyx_drone",
            baseModel = GlbHeroModel.SHADE_DEMON,
            isOriginalBase = true
        ),
        CharacterVisualStyle(
            styleId = "kami",
            baseModel = GlbHeroModel.NOVA_VALKYRIE,
            isOriginalBase = true
        ),
        CharacterVisualStyle(
            styleId = "ryu",
            baseModel = GlbHeroModel.KAEL_RONIN,
            isOriginalBase = true
        ),

        // === MIKU Y RYO — PALETA FIJA SOBRE BASES GLB REALES ===
        CharacterVisualStyle(
            styleId = "miku",
            baseModel = GlbHeroModel.LYRA_ARCHMAGE,
            isOriginalBase = false,
            hairTintHex = 0xFF22D3EE,
            topsTintHex = 0xFFE2E8F0,
            bottomsTintHex = 0xFF1E293B,
            shoesTintHex = 0xFF00E5FF,
            eyeTintHex = 0xFF22D3EE,
            accessoryColorHex = 0xFF182233,
            neonColorHex = 0xFF00E5FF,
            neonIntensity = 1.45f,
            hiddenAccessories = setOf("crown", "staff"),
            scaleYMultiplier = 0.96f,
            scaleXZMultiplier = 0.97f
        ),
        CharacterVisualStyle(
            styleId = "ryo",
            baseModel = GlbHeroModel.NOVA_VALKYRIE,
            isOriginalBase = false,
            hairTintHex = 0xFF2563EB,
            topsTintHex = 0xFF1E3A5F,
            bottomsTintHex = 0xFF0F172A,
            shoesTintHex = 0xFF93C5FD,
            eyeTintHex = 0xFF3B82F6,
            accessoryColorHex = 0xFF1E293B,
            neonColorHex = 0xFF3B82F6,
            neonIntensity = 1.25f,
            hiddenAccessories = setOf("wings", "sword"),
            scaleYMultiplier = 0.98f,
            scaleXZMultiplier = 0.98f
        ),

        // === 14 PERSONAJES ORIGINALES (silueta + accesorios + paleta propios) ===
        CharacterVisualStyle(
            styleId = "sora_blade",
            baseModel = GlbHeroModel.KAEL_RONIN,
            isOriginalBase = false,
            hairTintHex = 0xFFE2E8F0,
            topsTintHex = 0xFF38BDF8,
            bottomsTintHex = 0xFF1E293B,
            shoesTintHex = 0xFFFACC15,
            eyeTintHex = 0xFF38BDF8,
            accessoryColorHex = 0xFF0C4A6E,
            neonColorHex = 0xFF38BDF8,
            neonIntensity = 1.35f,
            hiddenAccessories = setOf("drone"),
            scaleYMultiplier = 1.02f,
            scaleXZMultiplier = 0.97f
        ),
        CharacterVisualStyle(
            styleId = "akane_flare",
            baseModel = GlbHeroModel.SHADE_DEMON,
            isOriginalBase = false,
            hairTintHex = 0xFFDC2626,
            topsTintHex = 0xFF1F2937,
            bottomsTintHex = 0xFF111827,
            shoesTintHex = 0xFFFB923C,
            eyeTintHex = 0xFFEF4444,
            accessoryColorHex = 0xFF7C2D12,
            neonColorHex = 0xFFF97316,
            neonIntensity = 1.45f,
            hiddenAccessories = setOf("tail"),
            scaleYMultiplier = 0.99f,
            scaleXZMultiplier = 1.02f
        ),
        CharacterVisualStyle(
            styleId = "hikari_prism",
            baseModel = GlbHeroModel.LYRA_ARCHMAGE,
            isOriginalBase = false,
            hairTintHex = 0xFFD8B4FE,
            topsTintHex = 0xFFF5F3FF,
            bottomsTintHex = 0xFF4C1D95,
            shoesTintHex = 0xFFE879F9,
            eyeTintHex = 0xFFD946EF,
            accessoryColorHex = 0xFFEDE9FE,
            neonColorHex = 0xFFD946EF,
            neonIntensity = 1.50f,
            hiddenAccessories = setOf("cape"),
            scaleYMultiplier = 0.97f,
            scaleXZMultiplier = 0.96f
        ),
        CharacterVisualStyle(
            styleId = "kuro_fang",
            baseModel = GlbHeroModel.KAEL_RONIN,
            isOriginalBase = false,
            hairTintHex = 0xFF334155,
            topsTintHex = 0xFF0F172A,
            bottomsTintHex = 0xFF020617,
            shoesTintHex = 0xFF10B981,
            eyeTintHex = 0xFF10B981,
            accessoryColorHex = 0xFF064E3B,
            neonColorHex = 0xFF10B981,
            neonIntensity = 1.35f,
            hiddenAccessories = setOf("pauldrons"),
            scaleYMultiplier = 1.01f,
            scaleXZMultiplier = 0.98f
        ),
        CharacterVisualStyle(
            styleId = "mei_circuit",
            baseModel = GlbHeroModel.NOVA_VALKYRIE,
            isOriginalBase = false,
            hairTintHex = 0xFF475569,
            topsTintHex = 0xFFF59E0B,
            bottomsTintHex = 0xFF1F2937,
            shoesTintHex = 0xFFFBBF24,
            eyeTintHex = 0xFFF59E0B,
            accessoryColorHex = 0xFF451A03,
            neonColorHex = 0xFFFBBF24,
            neonIntensity = 1.30f,
            hiddenAccessories = setOf("halo", "sword"),
            scaleYMultiplier = 0.95f,
            scaleXZMultiplier = 0.98f
        ),
        CharacterVisualStyle(
            styleId = "ren_frost",
            baseModel = GlbHeroModel.NOVA_VALKYRIE,
            isOriginalBase = false,
            hairTintHex = 0xFFBAE6FD,
            topsTintHex = 0xFFF0F9FF,
            bottomsTintHex = 0xFF0C4A6E,
            shoesTintHex = 0xFF67E8F9,
            eyeTintHex = 0xFF06B6D4,
            accessoryColorHex = 0xFF075985,
            neonColorHex = 0xFF67E8F9,
            neonIntensity = 1.35f,
            hiddenAccessories = setOf("wings"),
            scaleYMultiplier = 1.03f,
            scaleXZMultiplier = 0.97f
        ),
        CharacterVisualStyle(
            styleId = "yuna_echo",
            baseModel = GlbHeroModel.LYRA_ARCHMAGE,
            isOriginalBase = false,
            hairTintHex = 0xFFC084FC,
            topsTintHex = 0xFF2E1065,
            bottomsTintHex = 0xFF1E1B4B,
            shoesTintHex = 0xFFA855F7,
            eyeTintHex = 0xFFE879F9,
            accessoryColorHex = 0xFF581C87,
            neonColorHex = 0xFFC084FC,
            neonIntensity = 1.40f,
            hiddenAccessories = setOf("staff", "halo"),
            scaleYMultiplier = 0.96f,
            scaleXZMultiplier = 0.96f
        ),
        CharacterVisualStyle(
            styleId = "daiki_bolt",
            baseModel = GlbHeroModel.KAEL_RONIN,
            isOriginalBase = false,
            hairTintHex = 0xFF92400E,
            topsTintHex = 0xFFEAB308,
            bottomsTintHex = 0xFF111827,
            shoesTintHex = 0xFFFEF08A,
            eyeTintHex = 0xFFFACC15,
            accessoryColorHex = 0xFF1F2937,
            neonColorHex = 0xFFFACC15,
            neonIntensity = 1.40f,
            hiddenAccessories = setOf("scarf", "sword"),
            scaleYMultiplier = 1.00f,
            scaleXZMultiplier = 1.03f
        ),
        CharacterVisualStyle(
            styleId = "nina_coral",
            baseModel = GlbHeroModel.NOVA_VALKYRIE,
            isOriginalBase = false,
            hairTintHex = 0xFFFB923C,
            topsTintHex = 0xFFFFF7ED,
            bottomsTintHex = 0xFF7C2D12,
            shoesTintHex = 0xFFFDBA74,
            eyeTintHex = 0xFFFB923C,
            accessoryColorHex = 0xFF9A3412,
            neonColorHex = 0xFFFB923C,
            neonIntensity = 1.25f,
            hiddenAccessories = setOf("visor", "sword"),
            scaleYMultiplier = 0.96f,
            scaleXZMultiplier = 0.99f
        ),
        CharacterVisualStyle(
            styleId = "toma_steel",
            baseModel = GlbHeroModel.SHADE_DEMON,
            isOriginalBase = false,
            hairTintHex = 0xFF94A3B8,
            topsTintHex = 0xFF475569,
            bottomsTintHex = 0xFF1E293B,
            shoesTintHex = 0xFFCBD5E1,
            eyeTintHex = 0xFFF59E0B,
            accessoryColorHex = 0xFF334155,
            neonColorHex = 0xFFF59E0B,
            neonIntensity = 1.20f,
            hiddenAccessories = setOf("horns", "tail", "cape"),
            scaleYMultiplier = 1.04f,
            scaleXZMultiplier = 1.04f
        ),
        CharacterVisualStyle(
            styleId = "haru_leaf",
            baseModel = GlbHeroModel.LYRA_ARCHMAGE,
            isOriginalBase = false,
            hairTintHex = 0xFF4ADE80,
            topsTintHex = 0xFF14532D,
            bottomsTintHex = 0xFF052E16,
            shoesTintHex = 0xFF86EFAC,
            eyeTintHex = 0xFF22C55E,
            accessoryColorHex = 0xFF166534,
            neonColorHex = 0xFF4ADE80,
            neonIntensity = 1.25f,
            hiddenAccessories = setOf("crown", "halo"),
            scaleYMultiplier = 0.98f,
            scaleXZMultiplier = 0.99f
        ),
        CharacterVisualStyle(
            styleId = "kira_velvet",
            baseModel = GlbHeroModel.SHADE_DEMON,
            isOriginalBase = false,
            hairTintHex = 0xFF9F1239,
            topsTintHex = 0xFF111827,
            bottomsTintHex = 0xFF1F2937,
            shoesTintHex = 0xFFF43F5E,
            eyeTintHex = 0xFFFB7185,
            accessoryColorHex = 0xFF4C0519,
            neonColorHex = 0xFFF43F5E,
            neonIntensity = 1.35f,
            hiddenAccessories = setOf("pauldrons", "horns"),
            scaleYMultiplier = 1.01f,
            scaleXZMultiplier = 0.96f
        ),
        CharacterVisualStyle(
            styleId = "shin_metro",
            baseModel = GlbHeroModel.KAEL_RONIN,
            isOriginalBase = false,
            hairTintHex = 0xFF1E293B,
            topsTintHex = 0xFF60A5FA,
            bottomsTintHex = 0xFF1E3A8A,
            shoesTintHex = 0xFFDBEAFE,
            eyeTintHex = 0xFF60A5FA,
            accessoryColorHex = 0xFF1E3A5F,
            neonColorHex = 0xFF60A5FA,
            neonIntensity = 1.20f,
            hiddenAccessories = setOf("drone", "pauldrons"),
            scaleYMultiplier = 0.99f,
            scaleXZMultiplier = 0.99f
        ),
        CharacterVisualStyle(
            styleId = "lina_spark",
            baseModel = GlbHeroModel.SHADE_DEMON,
            isOriginalBase = false,
            hairTintHex = 0xFFD97706,
            topsTintHex = 0xFF2DD4BF,
            bottomsTintHex = 0xFF134E4A,
            shoesTintHex = 0xFFCCFBF1,
            eyeTintHex = 0xFF14B8A6,
            accessoryColorHex = 0xFF0F766E,
            neonColorHex = 0xFF2DD4BF,
            neonIntensity = 1.35f,
            hiddenAccessories = setOf("horns", "tail", "pauldrons", "cape"),
            scaleYMultiplier = 0.95f,
            scaleXZMultiplier = 0.98f
        )
    ).associateBy { it.styleId }

    fun forSlot(slotId: String?): CharacterVisualStyle? =
        if (slotId == null) null else allBySlotId[slotId]
}

/**
 * Applies a [CharacterVisualStyle] safely to a loaded Filament/SceneView [ModelNode].
 * Leaves facial skin, mouth, eyelines, eyelashes, brows, and eye highlights untouched so
 * every anime face stays crisp and expressive.
 */
fun applyCharacterVisualStyle(node: ModelNode, style: CharacterVisualStyle?) {
    if (style == null) return
    val hidden = style.hiddenAccessories.map { it.lowercase() }

    // 1. Toggle real 3D accessory nodes for distinct silhouettes
    try {
        for (rn in node.renderableNodes) {
            val lowerName = rn.name?.lowercase() ?: continue
            val shouldHide = hidden.any { token -> lowerName.contains(token) }
            rn.isVisible = !shouldHide
        }
    } catch (_: Exception) {
        // Ignore if model node is tearing down
    }

    // 2. Apply material tints + neon emissive colors safely
    try {
        val instances = node.modelInstance.materialInstances
        for (mi in instances) {
            val name = mi.name ?: continue
            val lower = name.lowercase()

            // Always skip skin & delicate facial detail layers
            if (lower.contains("_skin") || lower.contains("facemouth") ||
                lower.contains("eyewhite") || lower.contains("eyeline") ||
                lower.contains("eyelash") || lower.contains("facebrow") ||
                lower.contains("eyehighlight") || lower.contains("eyeextra")
            ) {
                continue
            }

            val isHiddenMat = hidden.any { token -> lower.contains(token) }
            if (isHiddenMat) {
                continue
            }

            if (style.isOriginalBase) {
                // Reset textured layers back to neutral white multiplier when reusing instance
                if (lower.contains("_hair") || lower.contains("_tops") ||
                    lower.contains("_bottoms") || lower.contains("_shoes") ||
                    lower.contains("eyeiris") || lower.contains("accessoryneck")
                ) {
                    mi.setBaseColorSafe(0xFFFFFFFF, alpha = 1f)
                }
                continue
            }

            when {
                lower.contains("neon") -> {
                    val col = style.neonColorHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                    mi.setEmissiveSafe(col, intensity = style.neonIntensity)
                }
                lower.contains("accessory_") -> {
                    val col = style.accessoryColorHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
                lower.contains("_hair") -> {
                    val col = style.hairTintHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
                lower.contains("eyeiris") -> {
                    val col = style.eyeTintHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
                lower.contains("tops") || lower.contains("accessoryneck") -> {
                    val col = style.topsTintHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
                lower.contains("bottoms") -> {
                    val col = style.bottomsTintHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
                lower.contains("shoes") -> {
                    val col = style.shoesTintHex ?: continue
                    mi.setBaseColorSafe(col, alpha = 1f)
                }
            }
        }
    } catch (_: Exception) {
        // Safe guard during Filament teardown
    }
}

private fun MaterialInstance.setBaseColorSafe(argbHex: Long, alpha: Float) {
    try {
        if (!material.hasParameter("baseColorFactor")) return
        val r = ((argbHex shr 16) and 0xFF) / 255f
        val g = ((argbHex shr 8) and 0xFF) / 255f
        val b = (argbHex and 0xFF) / 255f
        setParameter("baseColorFactor", Colors.RgbaType.SRGB, r, g, b, alpha)
    } catch (_: Exception) {}
}

private fun MaterialInstance.setEmissiveSafe(argbHex: Long, intensity: Float) {
    try {
        if (!material.hasParameter("emissiveFactor")) return
        val r = (((argbHex shr 16) and 0xFF) / 255f) * intensity
        val g = (((argbHex shr 8) and 0xFF) / 255f) * intensity
        val b = ((argbHex and 0xFF) / 255f) * intensity
        setParameter("emissiveFactor", Colors.RgbType.SRGB, r, g, b)
    } catch (_: Exception) {}
}
