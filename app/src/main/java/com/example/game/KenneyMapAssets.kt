package com.example.game

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modular CC0 1.0 Kenney City Kit asset packs extracted from Nikagdx/Personajes into:
 *   app/src/main/assets/models/maps/roads/       (+ Textures/colormap.png)
 *   app/src/main/assets/models/maps/suburban/    (+ Textures/colormap.png)
 *   app/src/main/assets/models/maps/commercial/  (+ Textures/colormap.png)
 *
 * Keeping each kit in its own folder preserves its distinct Textures/colormap.png
 * referenced externally by every GLB in that kit.
 */
enum class KenneyKit(val folder: String) {
    ROADS("roads"),
    SUBURBAN("suburban"),
    COMMERCIAL("commercial")
}

data class KenneyPiece(
    val kit: KenneyKit,
    val fileName: String,
    /** Verified native model dimensions (width X, height Y, depth Z) from GLB accessor bounds. */
    val nativeW: Float,
    val nativeH: Float,
    val nativeD: Float
) {
    val key: String get() = "${kit.folder}/$fileName"
    val assetPath: String get() = "models/maps/${kit.folder}/$fileName"
}

data class KenneyPlacement(
    val piece: KenneyPiece,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotYDeg: Float = 0f,
    val scale: Float = 1f,
    val collidable: Boolean = false,
    val detailOnly: Boolean = false
) {
    /**
     * Exact axis-aligned collision box matching the piece's rotated footprint.
     */
    fun toColliderAabb(): AABB? {
        if (!collidable) return null
        val quarterTurn = ((rotYDeg.toInt() % 180) + 180) % 180 in 45..135
        val fullW = (if (quarterTurn) piece.nativeD else piece.nativeW) * scale
        val fullD = (if (quarterTurn) piece.nativeW else piece.nativeD) * scale
        val fullH = piece.nativeH * scale
        val pad = 0.92f
        return AABB(
            cx = x,
            cy = y + fullH * 0.5f,
            cz = z,
            hx = (fullW * 0.5f * pad).coerceAtLeast(0.35f),
            hy = (fullH * 0.5f).coerceAtLeast(0.5f),
            hz = (fullD * 0.5f * pad).coerceAtLeast(0.35f),
            color = 0xFF64748B,
            trimColor = 0xFF94A3B8,
            hasNeonTrim = false
        )
    }
}

object KenneyCityPieces {
    // Roads kit (1.0 x 1.0 tile units, resting flush at y = 0; road-straight runs along X at rotY = 0°)
    val ROAD_STRAIGHT = KenneyPiece(KenneyKit.ROADS, "road-straight.glb", 1.0f, 0.02f, 1.0f)
    val ROAD_CROSSING = KenneyPiece(KenneyKit.ROADS, "road-crossing.glb", 1.0f, 0.02f, 1.0f)
    val ROAD_CROSSROAD = KenneyPiece(KenneyKit.ROADS, "road-crossroad.glb", 1.0f, 0.02f, 1.0f)
    val ROAD_INTERSECTION = KenneyPiece(KenneyKit.ROADS, "road-intersection.glb", 1.0f, 0.02f, 1.0f)
    val ROAD_END = KenneyPiece(KenneyKit.ROADS, "road-end.glb", 1.0f, 0.02f, 1.0f)
    val TILE_LOW = KenneyPiece(KenneyKit.ROADS, "tile-low.glb", 1.0f, 0.02f, 1.0f)
    val LIGHT_SQUARE = KenneyPiece(KenneyKit.ROADS, "light-square.glb", 0.25f, 1.0f, 0.25f)
    val BARRIER = KenneyPiece(KenneyKit.ROADS, "construction-barrier.glb", 0.14f, 0.13f, 0.22f)
    val DUMPSTER = KenneyPiece(KenneyKit.ROADS, "dumpster.glb", 0.28f, 0.21f, 0.37f)

    // Suburban houses & trees kit
    val HOUSE_A = KenneyPiece(KenneyKit.SUBURBAN, "building-type-a.glb", 1.30f, 0.83f, 1.03f)
    val HOUSE_B = KenneyPiece(KenneyKit.SUBURBAN, "building-type-b.glb", 1.83f, 1.14f, 1.14f)
    val HOUSE_C = KenneyPiece(KenneyKit.SUBURBAN, "building-type-c.glb", 1.29f, 1.03f, 1.03f)
    val HOUSE_E = KenneyPiece(KenneyKit.SUBURBAN, "building-type-e.glb", 1.30f, 1.14f, 1.03f)
    val HOUSE_F = KenneyPiece(KenneyKit.SUBURBAN, "building-type-f.glb", 1.43f, 1.14f, 1.41f)
    val TREE_LARGE = KenneyPiece(KenneyKit.SUBURBAN, "tree-large.glb", 0.21f, 0.77f, 0.24f)
    val TREE_SMALL = KenneyPiece(KenneyKit.SUBURBAN, "tree-small.glb", 0.20f, 0.70f, 0.22f)

    // Commercial background buildings & skyscrapers kit
    val BLDG_A = KenneyPiece(KenneyKit.COMMERCIAL, "building-a.glb", 0.88f, 1.29f, 0.94f)
    val BLDG_B = KenneyPiece(KenneyKit.COMMERCIAL, "building-b.glb", 0.97f, 1.29f, 0.94f)
    val BLDG_D = KenneyPiece(KenneyKit.COMMERCIAL, "building-d.glb", 0.84f, 1.29f, 0.90f)
    val SKYSCRAPER_A = KenneyPiece(KenneyKit.COMMERCIAL, "building-skyscraper-a.glb", 1.36f, 2.88f, 1.36f)
    val SKYSCRAPER_B = KenneyPiece(KenneyKit.COMMERCIAL, "building-skyscraper-b.glb", 1.36f, 4.48f, 1.36f)
    val SKYSCRAPER_C = KenneyPiece(KenneyKit.COMMERCIAL, "building-skyscraper-c.glb", 1.28f, 4.08f, 1.39f)
}

/**
 * Compact, mobile-friendly CYBERCLUB street map built exclusively from the Kenney GLB kits:
 * - Unobstructed North-South central street (x = 0) with 3 crossroads and 2 zebra crossings
 * - Cross streets connecting East-West at z = -16, z = 0, z = +16
 * - Suburban houses lining both sides of the street
 * - Commercial buildings & skyscrapers framing the background skyline
 * - Reuses repeated pieces via GPU instancing (loadInstancedModel)
 */
object KenneyCityMapLayout {
    const val TILE = 8.0f
    const val HOUSE_SCALE = 6.2f
    const val BLDG_SCALE = 9.0f
    const val SKY_SCALE = 9.5f
    const val TREE_SCALE = 7.2f
    const val PROP_SCALE = 5.0f
    const val LAMP_SCALE = 5.4f
    const val MAP_HALF_SIZE = 28.0f

    val placements: List<KenneyPlacement> by lazy { buildPlacements() }

    val colliders: List<AABB> by lazy {
        placements.mapNotNull { it.toColliderAabb() }
    }

    private fun buildPlacements(): List<KenneyPlacement> {
        val list = ArrayList<KenneyPlacement>(128)

        // 1. Ground pad under the entire neighborhood (reuses tile-low.glb)
        for (gx in -4..4) {
            for (gz in -4..4) {
                list += KenneyPlacement(
                    piece = KenneyCityPieces.TILE_LOW,
                    x = gx * TILE,
                    y = -0.02f,
                    z = gz * TILE,
                    scale = TILE,
                    detailOnly = kotlin.math.abs(gx) == 4 || kotlin.math.abs(gz) == 4
                )
            }
        }

        // 2. Main North-South street along x = 0 with crossroads & zebra crossings
        list += KenneyPlacement(KenneyCityPieces.ROAD_INTERSECTION, 0f, 0f, -24f, rotYDeg = 0f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_CROSSROAD, 0f, 0f, -16f, rotYDeg = 0f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_CROSSING, 0f, 0f, -8f, rotYDeg = 90f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_CROSSROAD, 0f, 0f, 0f, rotYDeg = 0f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_CROSSING, 0f, 0f, 8f, rotYDeg = 90f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_CROSSROAD, 0f, 0f, 16f, rotYDeg = 0f, scale = TILE)
        list += KenneyPlacement(KenneyCityPieces.ROAD_INTERSECTION, 0f, 0f, 24f, rotYDeg = 180f, scale = TILE)

        // 3. Cross streets East-West at z = -24, -16, 0, +16, +24
        for (rz in listOf(-24f, -16f, 0f, 16f, 24f)) {
            list += KenneyPlacement(KenneyCityPieces.ROAD_END, -24f, 0f, rz, rotYDeg = 180f, scale = TILE)
            list += KenneyPlacement(KenneyCityPieces.ROAD_STRAIGHT, -16f, 0f, rz, rotYDeg = 0f, scale = TILE)
            list += KenneyPlacement(KenneyCityPieces.ROAD_STRAIGHT, -8f, 0f, rz, rotYDeg = 0f, scale = TILE)
            list += KenneyPlacement(KenneyCityPieces.ROAD_STRAIGHT, 8f, 0f, rz, rotYDeg = 0f, scale = TILE)
            list += KenneyPlacement(KenneyCityPieces.ROAD_STRAIGHT, 16f, 0f, rz, rotYDeg = 0f, scale = TILE)
            list += KenneyPlacement(KenneyCityPieces.ROAD_END, 24f, 0f, rz, rotYDeg = 0f, scale = TILE)
        }

        // 4. Houses lining BOTH sides of the main street & cross blocks (collidable)
        val housePairs = listOf(
            // West side facing street (rotY = 90°)
            Triple(KenneyCityPieces.HOUSE_A, -10.5f to -8f, 90f),
            Triple(KenneyCityPieces.HOUSE_C, -20.5f to -8f, 90f),
            Triple(KenneyCityPieces.HOUSE_E, -10.5f to 8f, 90f),
            Triple(KenneyCityPieces.HOUSE_B, -20.5f to 8f, 90f),
            // East side facing street (rotY = -90°)
            Triple(KenneyCityPieces.HOUSE_C, 10.5f to -8f, -90f),
            Triple(KenneyCityPieces.HOUSE_F, 20.5f to -8f, -90f),
            Triple(KenneyCityPieces.HOUSE_A, 10.5f to 8f, -90f),
            Triple(KenneyCityPieces.HOUSE_E, 20.5f to 8f, -90f)
        )
        for ((piece, xz, ry) in housePairs) {
            list += KenneyPlacement(
                piece = piece,
                x = xz.first,
                y = 0f,
                z = xz.second,
                rotYDeg = ry,
                scale = HOUSE_SCALE,
                collidable = true
            )
        }

        // 5. Commercial buildings & skyscrapers forming the skyline backdrop (collidable)
        val backgroundBuildings = listOf(
            // North background skyline behind main avenue (z = -35)
            KenneyPlacement(KenneyCityPieces.BLDG_A, -22f, 0f, -35f, rotYDeg = 0f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.SKYSCRAPER_A, -10f, 0f, -36f, rotYDeg = 0f, scale = SKY_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.SKYSCRAPER_B, 2f, 0f, -38f, rotYDeg = 0f, scale = SKY_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.SKYSCRAPER_C, 14f, 0f, -36f, rotYDeg = 0f, scale = SKY_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_D, 25f, 0f, -35f, rotYDeg = 0f, scale = BLDG_SCALE, collidable = true),
            // South backdrop behind player spawn (z = +35)
            KenneyPlacement(KenneyCityPieces.BLDG_B, -18f, 0f, 35f, rotYDeg = 180f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.SKYSCRAPER_A, 0f, 0f, 37f, rotYDeg = 180f, scale = SKY_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_A, 18f, 0f, 35f, rotYDeg = 180f, scale = BLDG_SCALE, collidable = true),
            // Outer West & East mid-rise blocks (x = ±34)
            KenneyPlacement(KenneyCityPieces.BLDG_D, -34f, 0f, -16f, rotYDeg = 90f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_B, -34f, 0f, 0f, rotYDeg = 90f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_A, -34f, 0f, 16f, rotYDeg = 90f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_A, 34f, 0f, -16f, rotYDeg = -90f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_D, 34f, 0f, 0f, rotYDeg = -90f, scale = BLDG_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BLDG_B, 34f, 0f, 16f, rotYDeg = -90f, scale = BLDG_SCALE, collidable = true)
        )
        list.addAll(backgroundBuildings)

        // 6. Tactical street cover near crossroads (collidable, leaving central x=0 lane open!)
        val coverProps = listOf(
            KenneyPlacement(KenneyCityPieces.BARRIER, -5.2f, 0f, -3.5f, rotYDeg = 90f, scale = PROP_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.BARRIER, 5.2f, 0f, 3.5f, rotYDeg = 90f, scale = PROP_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.DUMPSTER, -6.2f, 0f, 12.2f, rotYDeg = 0f, scale = PROP_SCALE, collidable = true),
            KenneyPlacement(KenneyCityPieces.DUMPSTER, 6.2f, 0f, -12.2f, rotYDeg = 180f, scale = PROP_SCALE, collidable = true)
        )
        list.addAll(coverProps)

        // 7. Street lamps along main avenue sidewalks (reused via instancing)
        for (lz in listOf(-12f, -4f, 4f, 12f)) {
            list += KenneyPlacement(KenneyCityPieces.LIGHT_SQUARE, -4.1f, 0f, lz, rotYDeg = 90f, scale = LAMP_SCALE, detailOnly = true)
            list += KenneyPlacement(KenneyCityPieces.LIGHT_SQUARE, 4.1f, 0f, lz, rotYDeg = -90f, scale = LAMP_SCALE, detailOnly = true)
        }

        // 8. Trees in suburban yards (reused via instancing)
        val treeCoords = listOf(
            Triple(-15.5f, -5.5f, KenneyCityPieces.TREE_LARGE),
            Triple(15.5f, -5.5f, KenneyCityPieces.TREE_SMALL),
            Triple(-15.5f, 5.5f, KenneyCityPieces.TREE_SMALL),
            Triple(15.5f, 5.5f, KenneyCityPieces.TREE_LARGE),
            Triple(-25.5f, -11.5f, KenneyCityPieces.TREE_LARGE),
            Triple(25.5f, -11.5f, KenneyCityPieces.TREE_LARGE),
            Triple(-25.5f, 11.5f, KenneyCityPieces.TREE_SMALL),
            Triple(25.5f, 11.5f, KenneyCityPieces.TREE_SMALL)
        )
        for ((tx, tz, piece) in treeCoords) {
            list += KenneyPlacement(piece, tx, 0f, tz, rotYDeg = (tx * 17f) % 360f, scale = TREE_SCALE, collidable = true, detailOnly = false)
        }

        return list
    }

    /** Counts how many GPU instances are needed per unique piece (for loadInstancedModel). */
    fun instanceCounts(includeDetail: Boolean): Map<KenneyPiece, Int> {
        val counts = linkedMapOf<KenneyPiece, Int>()
        for (p in placements) {
            if (p.detailOnly && !includeDetail) continue
            counts[p.piece] = (counts[p.piece] ?: 0) + 1
        }
        return counts
    }
}

/**
 * Copies the needed Kenney GLB pieces and each kit's Textures/colormap.png from APK assets
 * into filesDir/kenney_maps/<kit>/ so Filament resolves external texture URIs cleanly.
 */
object KenneyAssetCache {

    private const val CACHE_ROOT = "kenney_maps"
    private val copiedUris = ConcurrentHashMap<String, String>()
    private val copiedTextures = ConcurrentHashMap<KenneyKit, Boolean>()

    suspend fun preparePieces(
        context: Context,
        pieces: Collection<KenneyPiece>
    ): Result<Map<KenneyPiece, String>> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val result = linkedMapOf<KenneyPiece, String>()
        try {
            for (piece in pieces) {
                copiedUris[piece.key]?.let { cached ->
                    if (File(cached.removePrefix("file://")).exists()) {
                        result[piece] = cached
                        return@let
                    }
                }
                if (result.containsKey(piece)) continue

                val kitDir = File(appCtx.filesDir, "$CACHE_ROOT/${piece.kit.folder}").apply { mkdirs() }
                ensureKitTexturesCopied(appCtx, piece.kit, kitDir)

                val outFile = File(kitDir, piece.fileName)
                if (!outFile.exists() || outFile.length() < 256L) {
                    copyAsset(appCtx, piece.assetPath, outFile)
                }
                if (!outFile.exists() || outFile.length() < 256L) {
                    throw IOException("No se pudo copiar pieza ${piece.assetPath}")
                }
                val uri = "file://${outFile.absolutePath}"
                copiedUris[piece.key] = uri
                result[piece] = uri
            }
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ensureKitTexturesCopied(context: Context, kit: KenneyKit, kitDir: File) {
        val texDir = File(kitDir, "Textures").apply { mkdirs() }
        val target = File(texDir, "colormap.png")
        if (copiedTextures[kit] == true && target.exists() && target.length() > 128L) return
        val assetTexPath = "models/maps/${kit.folder}/Textures/colormap.png"
        copyAsset(context, assetTexPath, target)
        copiedTextures[kit] = target.exists() && target.length() > 128L
    }

    private fun copyAsset(context: Context, assetPath: String, target: File) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }
}
