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
        val half = KenneyCityMapLayout.MAP_HALF_SIZE
        val blocks = buildList {
            // Perimeter street boundaries matching outer commercial skyline
            addAll(perimeterWalls(half, 3.0f, 0xFF475569, 0xFF94A3B8))
            // Exact 1-to-1 collision AABBs generated directly from the Kenney GLB placements
            addAll(KenneyCityMapLayout.colliders)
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
            playerSpawns = listOf(Vec3(0f, 0f, 18f), Vec3(-2.5f, 0f, 18f), Vec3(2.5f, 0f, 18f)),
            enemySpawns = listOf(Vec3(0f, 0f, -18f), Vec3(-2.5f, 0f, -18f), Vec3(2.5f, 0f, -18f)),
            coverNodes = listOf(
                Vec3(-5.2f, 0f, -5.0f), Vec3(5.2f, 0f, 5.0f),
                Vec3(-6.2f, 0f, 14.0f), Vec3(6.2f, 0f, -14.0f),
                Vec3(-16f, 0f, 0f), Vec3(16f, 0f, 0f),
                Vec3(0f, 0f, -16f), Vec3(0f, 0f, 16f)
            ),
            lootSpawns = listOf(
                Vec3(-16f, 0f, -16f), Vec3(16f, 0f, -16f),
                Vec3(-16f, 0f, 16f), Vec3(16f, 0f, 16f),
                Vec3(-8f, 0f, 0f), Vec3(8f, 0f, 0f),
                Vec3(0f, 0f, -8f), Vec3(0f, 0f, 8f),
                Vec3(-12f, 0f, 0f), Vec3(12f, 0f, 0f),
                Vec3(-8f, 0f, -16f), Vec3(8f, 0f, -16f),
                Vec3(-8f, 0f, 16f), Vec3(8f, 0f, 16f),
                Vec3(0f, 0f, -24f), Vec3(0f, 0f, 24f),
                Vec3(-16f, 0f, -24f), Vec3(16f, 0f, -24f),
                Vec3(-16f, 0f, 24f), Vec3(16f, 0f, 24f)
            ),
            vehicleSpawns = listOf(
                Vec3(-16f, 0f, 0f), Vec3(16f, 0f, 0f),
                Vec3(0f, 0f, 16f), Vec3(0f, 0f, -16f)
            )
        )
    }
}
