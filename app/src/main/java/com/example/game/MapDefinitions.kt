package com.example.game

import com.example.data.model.MapId

data class MapGeometry(
    val id: MapId,
    val halfSize: Float,
    val floorColor: Long,
    val gridColor: Long,
    val fogColor: Long,
    val skyTopColor: Long,
    val skyBottomColor: Long,
    val blocks: List<AABB>,
    val playerSpawns: List<Vec3>,
    val enemySpawns: List<Vec3>,
    val coverNodes: List<Vec3>,
    val lootSpawns: List<Vec3> = emptyList(),
    val vehicleSpawns: List<Vec3> = emptyList()
)

object MapDefinitions {
    fun build(mapId: MapId): MapGeometry = bermudaMap(mapId)

    private fun perimeterWalls(half: Float, height: Float, wallColor: Long, trim: Long): List<AABB> {
        val t = 1.4f
        val hy = height * 0.5f
        return listOf(
            AABB(0f, hy, -half - t, half + t * 2, hy, t, wallColor, trim, hasNeonTrim = false),
            AABB(0f, hy, half + t, half + t * 2, hy, t, wallColor, trim, hasNeonTrim = false),
            AABB(-half - t, hy, 0f, t, hy, half + t * 2, wallColor, trim, hasNeonTrim = false),
            AABB(half + t, hy, 0f, t, hy, half + t * 2, wallColor, trim, hasNeonTrim = false)
        )
    }

    private fun defaultBrLoot(half: Float): List<Vec3> = listOf(
        Vec3(-half * 0.45f, 0f, -half * 0.45f), Vec3(half * 0.45f, 0f, -half * 0.45f),
        Vec3(-half * 0.45f, 0f, half * 0.45f), Vec3(half * 0.45f, 0f, half * 0.45f),
        Vec3(-14f, 0f, -20f), Vec3(14f, 0f, -20f), Vec3(-14f, 0f, 20f), Vec3(14f, 0f, 20f),
        Vec3(0f, 0f, -30f), Vec3(0f, 0f, 30f), Vec3(-30f, 0f, 0f), Vec3(30f, 0f, 0f),
        Vec3(-8f, 0f, -8f), Vec3(8f, 0f, 8f), Vec3(0f, 0f, 8f), Vec3(0f, 0f, -8f),
        Vec3(-24f, 0f, 18f), Vec3(24f, 0f, -18f), Vec3(-28f, 0f, 44f), Vec3(18f, 0f, 30f)
    )

    private fun bermudaMap(mapId: MapId): MapGeometry {
        val half = 64f
        val blocks = buildList {
            // Coastal rocky seawall boundary
            addAll(perimeterWalls(half, 2.4f, 0xFF6B7280, 0xFFE5C88B))

            // --- PEAK (North Mountain & Radio Tower / Antenna) ---
            add(AABB(0f, 3.5f, -48f, 12f, 3.5f, 10f, 0xFF6B7280, 0xFF3E7838, hasNeonTrim = false))
            add(AABB(0f, 10.6f, -48f, 2.2f, 2.6f, 2.2f, 0xFFEAE2CE, 0xFFB91C1C, hasNeonTrim = false))
            add(AABB(0f, 17.5f, -48f, 0.5f, 4.5f, 0.5f, 0xFFB91C1C, 0xFFF8FAFC, hasNeonTrim = false))

            // --- CLOCK TOWER & CITY (North-West) ---
            add(AABB(-36f, 5.0f, -32f, 6.0f, 5.0f, 6.0f, 0xFFE4C9A4, 0xFFB8523A, hasNeonTrim = false))
            add(AABB(-36f, 11.8f, -32f, 1.8f, 1.6f, 1.8f, 0xFFEAE2CE, 0xFFB8523A, hasNeonTrim = false))
            add(AABB(-22f, 4.0f, -32f, 4.5f, 4.0f, 4.5f, 0xFFEAE2CE, 0xFFB8523A, hasNeonTrim = false))
            add(AABB(-36f, 3.5f, -14f, 4.5f, 3.5f, 4.0f, 0xFFD98E73, 0xFF3B4859, hasNeonTrim = false))
            add(AABB(-18f, 3.0f, -48f, 4.8f, 3.0f, 3.8f, 0xFF9CB8A6, 0xFFB8523A, hasNeonTrim = false))

            // --- FACTORY & INDUSTRIAL PORT (South-East) ---
            add(AABB(36f, 4.5f, 36f, 8.5f, 4.5f, 6.5f, 0xFF94A3B8, 0xFFF59E0B, hasNeonTrim = false))
            add(AABB(22f, 2.0f, 42f, 3.2f, 2.0f, 2.0f, 0xFF1D4E89, 0xFFF8FAFC, hasNeonTrim = false))
            add(AABB(28f, 2.0f, 48f, 3.2f, 2.0f, 2.0f, 0xFFB91C1C, 0xFFF8FAFC, hasNeonTrim = false))
            add(AABB(44f, 3.0f, 20f, 3.5f, 3.0f, 4.5f, 0xFF64748B, 0xFFF59E0B, hasNeonTrim = false))

            // --- BEACH RESORT (South-West) ---
            add(AABB(-36f, 2.2f, 36f, 8.0f, 2.2f, 7.0f, 0xFFEAE2CE, 0xFFB8523A, hasNeonTrim = false))

            // --- MILL OUTPOST & WATCHTOWER (North-East) ---
            add(AABB(38f, 3.5f, -32f, 7.5f, 3.5f, 5.5f, 0xFFE4C9A4, 0xFFB8523A, hasNeonTrim = false))
            add(AABB(24f, 4.5f, -36f, 2.4f, 4.5f, 2.4f, 0xFF94A3B8, 0xFF3B4859, hasNeonTrim = false))

            // --- TACTICAL BUNKERS (Outer central ring, leaving center corridor clear) ---
            add(AABB(-14f, 1.5f, -14f, 2.2f, 1.5f, 2.2f, 0xFF94A3B8, 0xFF64748B, hasNeonTrim = false))
            add(AABB(14f, 1.5f, -14f, 2.2f, 1.5f, 2.2f, 0xFF94A3B8, 0xFF64748B, hasNeonTrim = false))
            add(AABB(-14f, 1.5f, 14f, 2.2f, 1.5f, 2.2f, 0xFF94A3B8, 0xFF64748B, hasNeonTrim = false))
            add(AABB(14f, 1.5f, 14f, 2.2f, 1.5f, 2.2f, 0xFF94A3B8, 0xFF64748B, hasNeonTrim = false))

            // --- COLLIDABLE TREE TRUNKS (Matched 1-to-1 with BermudaSceneBuilder) ---
            val treeCoords = listOf(
                Pair(-16f, -28f), Pair(16f, -28f), Pair(-16f, 28f), Pair(16f, 28f),
                Pair(-26f, -26f), Pair(26f, -26f), Pair(-26f, 26f), Pair(26f, 26f)
            )
            for ((tx, tz) in treeCoords) {
                add(AABB(tx, 2.2f, tz, 0.6f, 2.2f, 0.6f, 0xFF6B4423, 0xFF3F8C3F, hasNeonTrim = false))
            }
        }
        return MapGeometry(
            id = mapId,
            halfSize = half,
            floorColor = 0xFF4C8C42,
            gridColor = 0xFF5FA34E,
            fogColor = 0xFFC6E6FA,
            skyTopColor = 0xFF2B7CD3,
            skyBottomColor = 0xFFC6E6FA,
            blocks = blocks,
            playerSpawns = listOf(Vec3(0f, 0f, 18f), Vec3(-4f, 0f, 18f), Vec3(4f, 0f, 18f)),
            enemySpawns = listOf(Vec3(0f, 0f, -18f), Vec3(-4f, 0f, -18f), Vec3(4f, 0f, -18f)),
            coverNodes = listOf(
                Vec3(-14f, 0f, -14f), Vec3(14f, 0f, -14f),
                Vec3(-14f, 0f, 14f), Vec3(14f, 0f, 14f),
                Vec3(-24f, 0f, -24f), Vec3(24f, 0f, 24f),
                Vec3(0f, 0f, -28f), Vec3(0f, 0f, 28f)
            ),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(
                Vec3(-24f, 0f, 4f), Vec3(24f, 0f, -4f),
                Vec3(0f, 0f, 24f), Vec3(0f, 0f, -24f)
            )
        )
    }
}
