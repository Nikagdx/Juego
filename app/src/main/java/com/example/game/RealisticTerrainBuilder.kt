package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Placement descriptor for a real 3D .glb/.gltf environment model (trees, rocks, cliffs, crates, houses).
 */
data class EnvModelPlacement(
    val model: EnvGlbModel,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotYDeg: Float = 0f,
    val scaleMultiplier: Float = 1f,
    val detailOnly: Boolean = false
)

/**
 * Raw indexed triangle mesh (positions + normals + UVs) used for relief terrain and textured asphalt roads.
 */
data class ProceduralMeshData(
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val indices: IntArray
) {
    val vertexCount: Int get() = positions.size / 3
    val triangleCount: Int get() = indices.size / 3
}

/**
 * Generates realistic relief terrain, UV-mapped road ribbons, and 3D .glb placement layouts
 * matching MapDefinitions.bermudaMap() collision AABBs without using cubes/cylinders/spheres.
 */
object RealisticEnvironmentLayout {

    /**
     * Terrain height function: flat across playable roads, town plaza, and combat arena
     * so gameplay physics/spawns stay exact, transitioning smoothly into rolling hills
     * and the northern Peak ridge outside the combat lane.
     */
    fun sampleTerrainHeight(x: Float, z: Float, halfSize: Float): Float {
        val distFromCenter = sqrt(x * x + z * z)
        // Keep central arena and ring roads (±28m) completely flat for exact combat/driving
        val inFlatRoadRing = (kotlin.math.abs(x) <= 28f && kotlin.math.abs(z) <= 28f)
        if (inFlatRoadRing) return 0f

        // Smooth blend from flat interior out to rolling terrain around the island
        val edgeStart = 30f
        val edgeBlend = ((distFromCenter - edgeStart) / 28f).coerceIn(0f, 1f)
        val smoothBlend = edgeBlend * edgeBlend * (3f - 2f * edgeBlend)

        // Organic rolling hill waves (deterministic, smooth)
        val hills = (sin(x * 0.065f) * cos(z * 0.058f) * 2.4f +
            sin((x + z) * 0.038f) * 1.6f +
            cos((x - z * 0.8f) * 0.09f) * 0.8f) * smoothBlend

        // Peak ridge rising behind the northern tower area
        val peakDx = x / 22f
        val peakDz = (z + 58f) / 18f
        val peakDistSq = peakDx * peakDx + peakDz * peakDz
        val peakBump = if (peakDistSq < 1f) {
            val t = 1f - peakDistSq
            t * t * 6.5f
        } else 0f

        // Perimeter gentle rise framing the horizon
        val outerR = max(kotlin.math.abs(x), kotlin.math.abs(z))
        val rimRise = ((outerR - (halfSize + 4f)) / 24f).coerceIn(0f, 1f).let { it * it * 7.5f }

        // Keep southern beach / pier approaches gently sloped
        val beachFlatten = if (z > 32f && x < -10f && outerR < halfSize) 0.2f else 1f
        return ((hills + rimRise) * beachFlatten + peakBump).coerceAtLeast(-0.15f)
    }

    fun buildReliefTerrainMesh(halfSize: Float, gridResolution: Int = 44): ProceduralMeshData {
        val spanHalf = halfSize + 28f
        val res = gridResolution.coerceIn(12, 80)
        val vertsPerSide = res + 1
        val totalVerts = vertsPerSide * vertsPerSide
        val step = (spanHalf * 2f) / res
        val tileMeters = EnvPbrTexture.GRASS.tileMeters

        val positions = FloatArray(totalVerts * 3)
        val normals = FloatArray(totalVerts * 3)
        val uvs = FloatArray(totalVerts * 2)

        for (gz in 0..res) {
            val z = -spanHalf + gz * step
            for (gx in 0..res) {
                val x = -spanHalf + gx * step
                val y = sampleTerrainHeight(x, z, halfSize)
                val vIdx = gz * vertsPerSide + gx
                positions[vIdx * 3] = x
                positions[vIdx * 3 + 1] = y
                positions[vIdx * 3 + 2] = z

                uvs[vIdx * 2] = (x + spanHalf) / tileMeters
                uvs[vIdx * 2 + 1] = (z + spanHalf) / tileMeters

                // Central finite-difference normal
                val eps = step * 0.5f
                val hL = sampleTerrainHeight(x - eps, z, halfSize)
                val hR = sampleTerrainHeight(x + eps, z, halfSize)
                val hD = sampleTerrainHeight(x, z - eps, halfSize)
                val hU = sampleTerrainHeight(x, z + eps, halfSize)
                val nx = hL - hR
                val ny = 2f * eps
                val nz = hD - hU
                val invLen = 1f / sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                normals[vIdx * 3] = nx * invLen
                normals[vIdx * 3 + 1] = ny * invLen
                normals[vIdx * 3 + 2] = nz * invLen
            }
        }

        val indices = IntArray(res * res * 6)
        var iPtr = 0
        for (gz in 0 until res) {
            for (gx in 0 until res) {
                val a = gz * vertsPerSide + gx
                val b = a + 1
                val c = (gz + 1) * vertsPerSide + gx
                val d = c + 1
                indices[iPtr++] = a
                indices[iPtr++] = c
                indices[iPtr++] = b
                indices[iPtr++] = b
                indices[iPtr++] = c
                indices[iPtr++] = d
            }
        }
        return ProceduralMeshData(positions, normals, uvs, indices)
    }

    /**
     * UV-mapped asphalt road strips matching the exact ring road (±24m) and connecting avenues.
     */
    fun buildRoadRibbonMesh(halfSize: Float): ProceduralMeshData {
        val y = 0.045f
        val tile = EnvPbrTexture.ASPHALT.tileMeters
        val segments = listOf(
            // Outer ring road (±24)
            RoadQuad(-27.2f, -24f, 27.2f, -24f, width = 6.2f),
            RoadQuad(-27.2f, 24f, 27.2f, 24f, width = 6.2f),
            RoadQuad(-24f, -27.2f, -24f, 27.2f, width = 6.2f),
            RoadQuad(24f, -27.2f, 24f, 27.2f, width = 6.2f),
            // Central North-South and East-West avenues
            RoadQuad(0f, -halfSize * 0.72f, 0f, halfSize * 0.72f, width = 5.4f),
            RoadQuad(-halfSize * 0.72f, 0f, halfSize * 0.72f, 0f, width = 5.4f)
        )

        val positions = FloatArray(segments.size * 4 * 3)
        val normals = FloatArray(segments.size * 4 * 3)
        val uvs = FloatArray(segments.size * 4 * 2)
        val indices = IntArray(segments.size * 6)

        segments.forEachIndexed { sIdx, seg ->
            val dx = seg.x2 - seg.x1
            val dz = seg.z2 - seg.z1
            val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val rx = (-dz / len) * (seg.width * 0.5f)
            val rz = (dx / len) * (seg.width * 0.5f)
            val uMax = seg.width / tile
            val vMax = len / tile

            val vBase = sIdx * 4
            val p = arrayOf(
                floatArrayOf(seg.x1 - rx, y, seg.z1 - rz),
                floatArrayOf(seg.x1 + rx, y, seg.z1 + rz),
                floatArrayOf(seg.x2 - rx, y, seg.z2 - rz),
                floatArrayOf(seg.x2 + rx, y, seg.z2 + rz)
            )
            val uv = arrayOf(
                floatArrayOf(0f, 0f),
                floatArrayOf(uMax, 0f),
                floatArrayOf(0f, vMax),
                floatArrayOf(uMax, vMax)
            )
            for (k in 0 until 4) {
                val vi = vBase + k
                positions[vi * 3] = p[k][0]
                positions[vi * 3 + 1] = p[k][1]
                positions[vi * 3 + 2] = p[k][2]
                normals[vi * 3] = 0f
                normals[vi * 3 + 1] = 1f
                normals[vi * 3 + 2] = 0f
                uvs[vi * 2] = uv[k][0]
                uvs[vi * 2 + 1] = uv[k][1]
            }
            val iBase = sIdx * 6
            indices[iBase] = vBase
            indices[iBase + 1] = vBase + 2
            indices[iBase + 2] = vBase + 1
            indices[iBase + 3] = vBase + 1
            indices[iBase + 4] = vBase + 2
            indices[iBase + 5] = vBase + 3
        }
        return ProceduralMeshData(positions, normals, uvs, indices)
    }

    private data class RoadQuad(val x1: Float, val z1: Float, val x2: Float, val z2: Float, val width: Float)

    /**
     * Exact world placements for all real .glb / .gltf environment models.
     * Matches MapDefinitions.bermudaMap() collision AABBs 1-to-1.
     */
    fun buildPlacements(halfSize: Float): List<EnvModelPlacement> {
        val list = ArrayList<EnvModelPlacement>(64)

        // --- 1. HOUSES / BUILDINGS (Sketchfab CC-BY bundled in assets/environment/) ---
        list += EnvModelPlacement(EnvGlbModel.HOUSE_RURAL, -36f, 0f, -32f, rotYDeg = 0f, scaleMultiplier = 1.25f) // Clock Tower / Town square
        list += EnvModelPlacement(EnvGlbModel.HOUSE_BRICK, -22f, 0f, -32f, rotYDeg = 90f, scaleMultiplier = 1.05f)
        list += EnvModelPlacement(EnvGlbModel.HOUSE_OLD, -36f, 0f, -14f, rotYDeg = 180f, scaleMultiplier = 1.05f)
        list += EnvModelPlacement(EnvGlbModel.HOUSE_SUBURBAN, -18f, 0f, -48f, rotYDeg = 20f, scaleMultiplier = 1.0f)
        list += EnvModelPlacement(EnvGlbModel.HOUSE_RURAL, 38f, 0f, -32f, rotYDeg = -90f, scaleMultiplier = 1.1f) // Mill outpost
        list += EnvModelPlacement(EnvGlbModel.HOUSE_SUBURBAN, -36f, 0f, 36f, rotYDeg = 45f, scaleMultiplier = 1.15f) // Beach villa
        list += EnvModelPlacement(EnvGlbModel.HOUSE_OLD, 36f, 0f, 36f, rotYDeg = -135f, scaleMultiplier = 1.2f) // Factory / Warehouse zone

        // --- 2. MOUNTAINS & CLIFFS (Poly Haven CC0 coastal_cliff_04 + Sketchfab CC-BY mountains if bundled) ---
        list += EnvModelPlacement(EnvGlbModel.MOUNTAIN_TERRAIN, 0f, 0f, -54f, rotYDeg = 0f, scaleMultiplier = 1.0f)
        list += EnvModelPlacement(EnvGlbModel.MOUNTAIN_SNOW, -62f, -1f, -72f, rotYDeg = 28f, scaleMultiplier = 1.0f)
        list += EnvModelPlacement(EnvGlbModel.MOUNTAIN_RANGE, 64f, -1f, -68f, rotYDeg = -32f, scaleMultiplier = 1.0f)

        val cliffRing = listOf(
            Triple(-26f, -60f, 18f),
            Triple(0f, -52f, 0f),
            Triple(28f, -58f, -22f),
            Triple(-72f, -18f, 92f),
            Triple(72f, -10f, -86f),
            Triple(-68f, 44f, 130f),
            Triple(70f, 42f, -125f)
        )
        cliffRing.forEachIndexed { idx, (cx, cz, ry) ->
            val ty = sampleTerrainHeight(cx, cz, halfSize) - 0.8f
            list += EnvModelPlacement(
                EnvGlbModel.COASTAL_CLIFF,
                cx,
                ty,
                cz,
                rotYDeg = ry,
                scaleMultiplier = 0.9f + (idx % 3) * 0.15f,
                detailOnly = idx >= 5
            )
        }

        // --- 3. COLLIDABLE TREES (Poly Haven CC0, matching MapDefinitions treeCoords exactly) ---
        val mainTrees = listOf(
            Pair(-16f, -28f), Pair(16f, -28f), Pair(-16f, 28f), Pair(16f, 28f),
            Pair(-26f, -26f), Pair(26f, -26f), Pair(-26f, 26f), Pair(26f, 26f)
        )
        val treeModels = listOf(
            EnvGlbModel.PINE_TREE,
            EnvGlbModel.FIR_TREE,
            EnvGlbModel.TREE_SMALL,
            EnvGlbModel.ISLAND_TREE
        )
        mainTrees.forEachIndexed { idx, (tx, tz) ->
            val ty = sampleTerrainHeight(tx, tz, halfSize)
            list += EnvModelPlacement(
                model = treeModels[idx % treeModels.size],
                x = tx,
                y = ty,
                z = tz,
                rotYDeg = (idx * 73f) % 360f,
                scaleMultiplier = 0.92f + (idx % 3) * 0.12f
            )
        }

        // Scenic rim forest trees (hidden on LOW graphics for smooth phone FPS)
        val extraTrees = listOf(
            Pair(-48f, -48f), Pair(-52f, -12f), Pair(-50f, 14f), Pair(-48f, 46f),
            Pair(48f, -46f), Pair(52f, -16f), Pair(52f, 4f), Pair(50f, 46f),
            Pair(-8f, 46f), Pair(12f, 50f), Pair(-12f, -52f), Pair(14f, -50f),
            Pair(-44f, 6f), Pair(40f, -14f), Pair(-6f, 34f), Pair(10f, -34f)
        )
        extraTrees.forEachIndexed { idx, (tx, tz) ->
            val ty = sampleTerrainHeight(tx, tz, halfSize)
            list += EnvModelPlacement(
                model = treeModels[(idx + 1) % treeModels.size],
                x = tx,
                y = ty,
                z = tz,
                rotYDeg = (idx * 117f) % 360f,
                scaleMultiplier = 0.85f + (idx % 4) * 0.14f,
                detailOnly = true
            )
        }

        // --- 4. BOULDERS (Poly Haven CC0 boulder_01) ---
        val rocks = listOf(
            Pair(-58f, -24f), Pair(-58f, 26f), Pair(58f, -22f), Pair(58f, 28f),
            Pair(-28f, 58f), Pair(22f, 56f), Pair(-18f, -58f), Pair(32f, -56f),
            Pair(-10f, -20f), Pair(10f, 20f)
        )
        rocks.forEachIndexed { idx, (rx, rz) ->
            val ty = sampleTerrainHeight(rx, rz, halfSize) - 0.15f
            list += EnvModelPlacement(
                model = EnvGlbModel.BOULDER,
                x = rx,
                y = ty,
                z = rz,
                rotYDeg = (idx * 57f) % 360f,
                scaleMultiplier = 0.8f + (idx % 3) * 0.3f,
                detailOnly = idx >= 4 && idx < 8
            )
        }

        // --- 5. CRATES & BARRELS (Poly Haven CC0, matching tactical bunkers & industrial cover) ---
        val bunkerCoords = listOf(
            Pair(-14f, -14f), Pair(14f, -14f),
            Pair(-14f, 14f), Pair(14f, 14f)
        )
        bunkerCoords.forEachIndexed { idx, (bx, bz) ->
            list += EnvModelPlacement(EnvGlbModel.WOODEN_CRATE_1, bx, 0f, bz, rotYDeg = idx * 45f, scaleMultiplier = 1.1f)
            list += EnvModelPlacement(EnvGlbModel.WOODEN_CRATE_2, bx + 1.55f, 0f, bz + 0.55f, rotYDeg = (idx * 30f + 15f), scaleMultiplier = 0.95f)
            list += EnvModelPlacement(EnvGlbModel.BARREL_METAL, bx - 1.45f, 0f, bz + 0.95f, rotYDeg = idx * 20f, scaleMultiplier = 1.0f)
        }
        // Port & factory supply stacks
        list += EnvModelPlacement(EnvGlbModel.WOODEN_BARRELS, 22f, 0f, 42f, rotYDeg = 18f, scaleMultiplier = 1.25f)
        list += EnvModelPlacement(EnvGlbModel.WOODEN_CRATE_1, 28f, 0f, 48f, rotYDeg = -25f, scaleMultiplier = 1.3f)
        list += EnvModelPlacement(EnvGlbModel.BARREL_METAL, 44f, 0f, 20f, rotYDeg = 0f, scaleMultiplier = 1.15f)
        list += EnvModelPlacement(EnvGlbModel.WOODEN_CRATE_2, 24f, 0f, -36f, rotYDeg = 40f, scaleMultiplier = 1.15f)

        return list
    }
}
