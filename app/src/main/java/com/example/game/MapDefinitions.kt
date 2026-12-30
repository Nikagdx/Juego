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
    // Scale the full world and all gameplay coordinates together.
    private const val WORLD_SCALE = 1.35f

    fun build(mapId: MapId): MapGeometry {
        val base = when (mapId) {
            MapId.NEON_CITY -> neonCity()
            MapId.BLACK_FACTORY -> blackFactory()
            MapId.CYBER_PORT -> cyberPort()
            MapId.DESERT -> desert()
            MapId.NEON_FOREST -> neonForest()
            MapId.MILITARY_BASE -> militaryBase()
            MapId.CYBER_ARENA -> cyberArena()
        }
        return base.copy(
            halfSize = base.halfSize * WORLD_SCALE,
            blocks = base.blocks.map { b ->
                b.copy(cx = b.cx * WORLD_SCALE, cy = b.cy * WORLD_SCALE, cz = b.cz * WORLD_SCALE,
                    hx = b.hx * WORLD_SCALE, hy = b.hy * WORLD_SCALE, hz = b.hz * WORLD_SCALE)
            },
            playerSpawns = base.playerSpawns.map { it.copy(x = it.x * WORLD_SCALE, y = it.y * WORLD_SCALE, z = it.z * WORLD_SCALE) },
            enemySpawns = base.enemySpawns.map { it.copy(x = it.x * WORLD_SCALE, y = it.y * WORLD_SCALE, z = it.z * WORLD_SCALE) },
            coverNodes = base.coverNodes.map { it.copy(x = it.x * WORLD_SCALE, y = it.y * WORLD_SCALE, z = it.z * WORLD_SCALE) },
            lootSpawns = base.lootSpawns.map { it.copy(x = it.x * WORLD_SCALE, y = it.y * WORLD_SCALE, z = it.z * WORLD_SCALE) },
            vehicleSpawns = base.vehicleSpawns.map { it.copy(x = it.x * WORLD_SCALE, y = it.y * WORLD_SCALE, z = it.z * WORLD_SCALE) }
        )
    }

    private fun perimeterWalls(half: Float, height: Float, wallColor: Long, trim: Long): List<AABB> {
        val t = 1.4f
        val hy = height * 0.5f
        return listOf(
            AABB(0f, hy, -half - t, half + t * 2, hy, t, wallColor, trim),
            AABB(0f, hy, half + t, half + t * 2, hy, t, wallColor, trim),
            AABB(-half - t, hy, 0f, t, hy, half + t * 2, wallColor, trim),
            AABB(half + t, hy, 0f, t, hy, half + t * 2, wallColor, trim)
        )
    }

    private fun defaultBrLoot(half: Float): List<Vec3> = listOf(
        Vec3(-half * 0.55f, 0f, -half * 0.55f), Vec3(half * 0.55f, 0f, -half * 0.55f),
        Vec3(-half * 0.55f, 0f, half * 0.55f), Vec3(half * 0.55f, 0f, half * 0.55f),
        Vec3(-14f, 0f, -8f), Vec3(14f, 0f, -8f), Vec3(-14f, 0f, 8f), Vec3(14f, 0f, 8f),
        Vec3(0f, 0f, -20f), Vec3(0f, 0f, 20f), Vec3(-22f, 0f, 0f), Vec3(22f, 0f, 0f),
        Vec3(-6f, 0f, -6f), Vec3(6f, 0f, 6f), Vec3(0f, 0f, 6f), Vec3(0f, 0f, -6f)
    )

    private fun neonCity(): MapGeometry {
        val half = 48f
        val blocks = buildList {
            addAll(perimeterWalls(half, 8.5f, 0xFF101830, 0xFF00E5FF))
            // Skyscrapers & towers
            add(AABB(-26f, 8.5f, -24f, 5.2f, 8.5f, 5.5f, 0xFF121C3A, 0xFFFF2A85))
            add(AABB(26f, 9.5f, -24f, 5.2f, 9.5f, 5.5f, 0xFF141E3E, 0xFF00E5FF))
            add(AABB(-26f, 7.8f, 24f, 5.2f, 7.8f, 5.5f, 0xFF18143A, 0xFF9D4EDD))
            add(AABB(26f, 8.2f, 24f, 5.2f, 8.2f, 5.5f, 0xFF121C3A, 0xFF00E5FF))
            // Explorable building walls with open doorway lanes
            add(AABB(-10f, 2.5f, -10f, 3.8f, 2.5f, 0.7f, 0xFF182442, 0xFF00E5FF))
            add(AABB(10f, 2.5f, -10f, 3.8f, 2.5f, 0.7f, 0xFF182442, 0xFFFF2A85))
            add(AABB(-10f, 2.5f, 10f, 3.8f, 2.5f, 0.7f, 0xFF182442, 0xFF9D4EDD))
            add(AABB(10f, 2.5f, 10f, 3.8f, 2.5f, 0.7f, 0xFF182442, 0xFF00E5FF))
            // Central Cyberclub Monument
            add(AABB(0f, 2.6f, 0f, 2.2f, 2.6f, 2.2f, 0xFF182442, 0xFF00E5FF))
            // Street barriers & kiosks
            add(AABB(-16f, 1.1f, 0f, 1.4f, 1.1f, 3.2f, 0xFF1C2340, 0xFFFF2A85))
            add(AABB(16f, 1.1f, 0f, 1.4f, 1.1f, 3.2f, 0xFF1C2340, 0xFF9D4EDD))
            add(AABB(0f, 0.95f, -17f, 3.6f, 0.95f, 1.0f, 0xFF1E2949, 0xFF00E5FF))
            add(AABB(0f, 0.95f, 17f, 3.6f, 0.95f, 1.0f, 0xFF1E2949, 0xFFFF2A85))
            add(AABB(-36f, 1.4f, 0f, 2.5f, 1.4f, 5.2f, 0xFF16213E, 0xFF00E5FF))
            add(AABB(36f, 1.4f, 0f, 2.5f, 1.4f, 5.2f, 0xFF16213E, 0xFFFF2A85))
            // Overhead neon skybridges
            add(AABB(0f, 8.8f, -20f, 18f, 0.55f, 1.8f, 0xFF101933, 0xFF9D4EDD, true, false, false))
            add(AABB(0f, 8.8f, 20f, 18f, 0.55f, 1.8f, 0xFF101933, 0xFF00E5FF, true, false, false))
        }
        return MapGeometry(
            id = MapId.NEON_CITY, halfSize = half,
            floorColor = 0xFF0A1228, gridColor = 0xFF16335A, fogColor = 0xFF070C1E,
            skyTopColor = 0xFF040714, skyBottomColor = 0xFF18123D, blocks = blocks,
            playerSpawns = listOf(Vec3(0f, 0f, 22f), Vec3(-4.5f, 0f, 22f)),
            enemySpawns = listOf(Vec3(0f, 0f, -22f), Vec3(4.5f, 0f, -22f)),
            coverNodes = listOf(Vec3(-10f, 0f, -8f), Vec3(10f, 0f, -8f), Vec3(-12f, 0f, 0f), Vec3(12f, 0f, 0f), Vec3(0f, 0f, -18f), Vec3(-10f, 0f, 8f), Vec3(10f, 0f, 8f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(-20f, 0f, 10f), Vec3(20f, 0f, -12f))
        )
    }

    private fun blackFactory(): MapGeometry {
        val half = 46f
        val blocks = buildList {
            addAll(perimeterWalls(half, 7.0f, 0xFF141822, 0xFFFFC83D))
            // Industrial shipping containers & warehouses
            for (sx in listOf(-14f, 14f)) {
                for (sz in listOf(-12f, 12f)) {
                    add(AABB(sx, 1.8f, sz, 4.6f, 1.8f, 1.8f, 0xFF222938, if (sx < 0) 0xFF00E5FF else 0xFFFFC83D))
                }
            }
            add(AABB(-6.5f, 2.6f, 0f, 1.8f, 2.6f, 4.6f, 0xFF1C202C, 0xFFFF2A85))
            add(AABB(6.5f, 2.6f, 0f, 1.8f, 2.6f, 4.6f, 0xFF1C202C, 0xFF00E5FF))
            add(AABB(-30f, 4.2f, -28f, 4.2f, 4.2f, 4.2f, 0xFF192230, 0xFF00F5A0))
            add(AABB(30f, 4.2f, -28f, 4.2f, 4.2f, 4.2f, 0xFF192230, 0xFF00F5A0))
            add(AABB(-30f, 4.2f, 28f, 4.2f, 4.2f, 4.2f, 0xFF192230, 0xFFFFC83D))
            add(AABB(30f, 4.2f, 28f, 4.2f, 4.2f, 4.2f, 0xFF192230, 0xFFFFC83D))
            add(AABB(0f, 7.2f, 0f, 30f, 0.5f, 1.2f, 0xFF1C222D, 0xFFFFC83D, true, false, false))
        }
        return MapGeometry(
            id = MapId.BLACK_FACTORY, halfSize = half,
            floorColor = 0xFF0D1119, gridColor = 0xFF222D3D, fogColor = 0xFF090C12,
            skyTopColor = 0xFF05070B, skyBottomColor = 0xFF191D2B, blocks = blocks,
            playerSpawns = listOf(Vec3(0f, 0f, 20f), Vec3(4f, 0f, 19f)),
            enemySpawns = listOf(Vec3(0f, 0f, -20f), Vec3(-4f, 0f, -19f)),
            coverNodes = listOf(Vec3(-12f, 0f, -8f), Vec3(12f, 0f, -8f), Vec3(-9f, 0f, 0f), Vec3(9f, 0f, 0f), Vec3(0f, 0f, -15f), Vec3(0f, 0f, 15f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(0f, 0f, 26f), Vec3(-22f, 0f, -18f))
        )
    }

    private fun cyberPort(): MapGeometry {
        val half = 50f
        val blocks = buildList {
            addAll(perimeterWalls(half, 7.5f, 0xFF0D1B2A, 0xFF00E5FF))
            // Cargo ship hulls & harbor containers
            add(AABB(-24f, 2.6f, -16f, 4.5f, 2.6f, 11f, 0xFF1B263B, 0xFF00E5FF))
            add(AABB(24f, 2.6f, 16f, 4.5f, 2.6f, 11f, 0xFF1B263B, 0xFF9D4EDD))
            for (z in listOf(-26f, -10f, 8f, 24f)) {
                add(AABB(0f, 1.5f, z, 5.2f, 1.5f, 1.8f, 0xFF203A52, 0xFF38BDF8))
            }
            add(AABB(-12f, 5.2f, 12f, 2.2f, 5.2f, 2.2f, 0xFF132238, 0xFFFFC83D))
            add(AABB(12f, 5.2f, -12f, 2.2f, 5.2f, 2.2f, 0xFF132238, 0xFFFFC83D))
            add(AABB(0f, 8.6f, 0f, 22f, 0.55f, 1.5f, 0xFF0F2035, 0xFF00E5FF, true, false, false))
        }
        return MapGeometry(
            id = MapId.CYBER_PORT, halfSize = half,
            floorColor = 0xFF081422, gridColor = 0xFF143554, fogColor = 0xFF06101E,
            skyTopColor = 0xFF030A14, skyBottomColor = 0xFF122645, blocks = blocks,
            playerSpawns = listOf(Vec3(-6f, 0f, 22f), Vec3(0f, 0f, 22f)),
            enemySpawns = listOf(Vec3(6f, 0f, -22f), Vec3(0f, 0f, -22f)),
            coverNodes = listOf(Vec3(0f, 0f, -14f), Vec3(0f, 0f, 14f), Vec3(-14f, 0f, 0f), Vec3(14f, 0f, 0f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(26f, 0f, -14f), Vec3(-26f, 0f, 14f))
        )
    }

    private fun desert(): MapGeometry {
        val half = 52f
        val blocks = buildList {
            addAll(perimeterWalls(half, 6.5f, 0xFF3A2B1F, 0xFFFFC83D))
            // Abandoned concrete ruins & central radio tower
            add(AABB(0f, 7.5f, 0f, 2.6f, 7.5f, 2.6f, 0xFF3D332B, 0xFFC084FC))
            for (sx in listOf(-22f, 22f)) {
                for (sz in listOf(-22f, 22f)) {
                    add(AABB(sx, 2.2f, sz, 4.8f, 2.2f, 3.2f, 0xFF47372A, 0xFFFFC83D))
                }
            }
            add(AABB(-12f, 1.1f, -4f, 2.5f, 1.1f, 1.1f, 0xFF5C4532, 0xFF38BDF8))
            add(AABB(12f, 1.1f, 4f, 2.5f, 1.1f, 1.1f, 0xFF5C4532, 0xFF38BDF8))
            add(AABB(0f, 1.4f, -28f, 5.5f, 1.4f, 1.6f, 0xFF4E3D2E, 0xFFFF6B35))
            add(AABB(0f, 1.4f, 28f, 5.5f, 1.4f, 1.6f, 0xFF4E3D2E, 0xFFFF6B35))
        }
        return MapGeometry(
            id = MapId.DESERT, halfSize = half,
            floorColor = 0xFF2B2118, gridColor = 0xFF4D3928, fogColor = 0xFF1F171A,
            skyTopColor = 0xFF121830, skyBottomColor = 0xFF402926, blocks = blocks,
            playerSpawns = listOf(Vec3(-5f, 0f, 24f), Vec3(2f, 0f, 24f)),
            enemySpawns = listOf(Vec3(5f, 0f, -24f), Vec3(-2f, 0f, -24f)),
            coverNodes = listOf(Vec3(-12f, 0f, -2f), Vec3(12f, 0f, 2f), Vec3(-18f, 0f, 18f), Vec3(18f, 0f, -18f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(-16f, 0f, -26f), Vec3(16f, 0f, 26f))
        )
    }

    private fun neonForest(): MapGeometry {
        val half = 50f
        val blocks = buildList {
            addAll(perimeterWalls(half, 7.2f, 0xFF0B1F24, 0xFF00F5A0))
            // Bioluminescent tree trunks & watchtowers
            val trees = listOf(
                -18f to -14f, -26f to 8f, -12f to 22f, 18f to -14f, 26f to 8f, 12f to 22f,
                -32f to -28f, 32f to -28f, -32f to 28f, 32f to 28f, -8f to -6f, 8f to 6f
            )
            trees.forEachIndexed { idx, (x, z) ->
                add(AABB(x, 4.4f, z, 1.15f, 4.4f, 1.15f, 0xFF12262E, if (idx % 2 == 0) 0xFF00E5FF else 0xFFA855F7))
            }
            // Central bunker & bridge deck
            add(AABB(0f, 2.2f, -12f, 5.5f, 2.2f, 2.8f, 0xFF152538, 0xFF00E5FF))
            add(AABB(0f, 0.4f, 12f, 8.5f, 0.4f, 2.6f, 0xFF1E2D3D, 0xFF00F5A0, true, false, false))
        }
        return MapGeometry(
            id = MapId.NEON_FOREST, halfSize = half,
            floorColor = 0xFF071A1D, gridColor = 0xFF12383D, fogColor = 0xFF071422,
            skyTopColor = 0xFF040B1A, skyBottomColor = 0xFF13223D, blocks = blocks,
            playerSpawns = listOf(Vec3(0f, 0f, 22f), Vec3(-4f, 0f, 22f)),
            enemySpawns = listOf(Vec3(0f, 0f, -22f), Vec3(4f, 0f, -22f)),
            coverNodes = listOf(Vec3(-10f, 0f, -8f), Vec3(10f, 0f, 4f), Vec3(-18f, 0f, -10f), Vec3(18f, 0f, -10f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(0f, 0f, 28f), Vec3(24f, 0f, -2f))
        )
    }

    private fun militaryBase(): MapGeometry {
        val half = 50f
        val blocks = buildList {
            addAll(perimeterWalls(half, 8.0f, 0xFF1C222B, 0xFFFF2A85))
            // Hangars & radar bunker
            add(AABB(-22f, 3.2f, -20f, 6.2f, 3.2f, 4.2f, 0xFF26303D, 0xFF38BDF8))
            add(AABB(22f, 3.2f, -20f, 6.2f, 3.2f, 4.2f, 0xFF26303D, 0xFFFFC83D))
            add(AABB(0f, 2.8f, 18f, 7.5f, 2.8f, 3.5f, 0xFF202A36, 0xFF00E5FF))
            add(AABB(0f, 6.2f, 0f, 2.4f, 6.2f, 2.4f, 0xFF1E2633, 0xFFFF2A85))
            // Perimeter sandbag barriers
            for (x in listOf(-14f, 14f)) {
                add(AABB(x, 1.0f, 0f, 3.2f, 1.0f, 0.9f, 0xFF343E4F, 0xFF00E5FF))
                add(AABB(x, 1.0f, -10f, 3.2f, 1.0f, 0.9f, 0xFF343E4F, 0xFFFFC83D))
            }
        }
        return MapGeometry(
            id = MapId.MILITARY_BASE, halfSize = half,
            floorColor = 0xFF10151E, gridColor = 0xFF253042, fogColor = 0xFF0A0F1A,
            skyTopColor = 0xFF050810, skyBottomColor = 0xFF1A1F33, blocks = blocks,
            playerSpawns = listOf(Vec3(-5f, 0f, 26f), Vec3(0f, 0f, 26f)),
            enemySpawns = listOf(Vec3(5f, 0f, -26f), Vec3(0f, 0f, -26f)),
            coverNodes = listOf(Vec3(-14f, 0f, 2f), Vec3(14f, 0f, 2f), Vec3(-14f, 0f, -8f), Vec3(14f, 0f, -8f)),
            lootSpawns = defaultBrLoot(half),
            vehicleSpawns = listOf(Vec3(-26f, 0f, 16f), Vec3(26f, 0f, 16f))
        )
    }

    private fun cyberArena(): MapGeometry {
        val half = 24f
        val blocks = buildList {
            addAll(perimeterWalls(half, 5.2f, 0xFF111834, 0xFF9D4EDD))
            add(AABB(0f, 1.8f, 0f, 2.6f, 1.8f, 2.6f, 0xFF19224A, 0xFF00E5FF))
            add(AABB(-9.5f, 1.25f, 0f, 1.1f, 1.25f, 4.4f, 0xFF1E2250, 0xFFFF2A85))
            add(AABB(9.5f, 1.25f, 0f, 1.1f, 1.25f, 4.4f, 0xFF1E2250, 0xFFFF2A85))
            add(AABB(-7.5f, 1.0f, -9.5f, 2.8f, 1.0f, 0.8f, 0xFF17274E, 0xFF00E5FF))
            add(AABB(7.5f, 1.0f, -9.5f, 2.8f, 1.0f, 0.8f, 0xFF17274E, 0xFF00E5FF))
            add(AABB(-7.5f, 1.0f, 9.5f, 2.8f, 1.0f, 0.8f, 0xFF17274E, 0xFF00E5FF))
            add(AABB(7.5f, 1.0f, 9.5f, 2.8f, 1.0f, 0.8f, 0xFF17274E, 0xFF00E5FF))
            add(AABB(-16f, 4.5f, -15f, 1.5f, 4.5f, 1.5f, 0xFF1D1848, 0xFF9D4EDD))
            add(AABB(16f, 4.5f, -15f, 1.5f, 4.5f, 1.5f, 0xFF1D1848, 0xFF9D4EDD))
            add(AABB(-16f, 4.5f, 15f, 1.5f, 4.5f, 1.5f, 0xFF1D1848, 0xFF9D4EDD))
            add(AABB(16f, 4.5f, 15f, 1.5f, 4.5f, 1.5f, 0xFF1D1848, 0xFF9D4EDD))
        }
        return MapGeometry(
            id = MapId.CYBER_ARENA, halfSize = half,
            floorColor = 0xFF080E24, gridColor = 0xFF281F5B, fogColor = 0xFF06091A,
            skyTopColor = 0xFF050718, skyBottomColor = 0xFF201047, blocks = blocks,
            playerSpawns = listOf(Vec3(0f, 0f, 18f), Vec3(-4f, 0f, 18f)),
            enemySpawns = listOf(Vec3(0f, 0f, -18f), Vec3(4f, 0f, -18f)),
            coverNodes = listOf(Vec3(-7.5f, 0f, -7.2f), Vec3(7.5f, 0f, -7.2f), Vec3(-7.5f, 0f, 7.2f), Vec3(7.5f, 0f, 7.2f), Vec3(-11.8f, 0f, 0f), Vec3(11.8f, 0f, 0f))
        )
    }
}
