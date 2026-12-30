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
    private const val WORLD_SCALE = 1.82f

    fun build(mapId: MapId): MapGeometry {
        val base = when (mapId) {
            MapId.NEON_CITY -> neonCity()
            MapId.BLACK_FACTORY -> blackFactory()
            MapId.CYBER_PORT -> cyberPort()
            MapId.DESERT -> desert()
            MapId.NEON_FOREST -> neonForest()
            MapId.MILITARY_BASE -> militaryBase()
            MapId.BERMUDA -> bermuda()
            MapId.CYBER_ARENA -> cyberArena()
        }
        val palette = when (mapId) {
            MapId.NEON_CITY -> intArrayOf(0xFF34465A.toInt(), 0xFF617C91.toInt(), 0xFF718BA0.toInt(), 0xFF1B3655.toInt(), 0xFF8EAEC2.toInt())
            MapId.BLACK_FACTORY -> intArrayOf(0xFF41494E.toInt(), 0xFF6C777B.toInt(), 0xFF657078.toInt(), 0xFF25323B.toInt(), 0xFF78878C.toInt())
            MapId.CYBER_PORT -> intArrayOf(0xFF34515B.toInt(), 0xFF5B8994.toInt(), 0xFF6B9AA9.toInt(), 0xFF1C536F.toInt(), 0xFF8DB9C5.toInt())
            MapId.DESERT -> intArrayOf(0xFFB79A68.toInt(), 0xFFD0B77F.toInt(), 0xFFE6C58D.toInt(), 0xFFB77D4E.toInt(), 0xFFE8C18A.toInt())
            MapId.NEON_FOREST -> intArrayOf(0xFF315B3C.toInt(), 0xFF5F9460.toInt(), 0xFF8DB68A.toInt(), 0xFF234B55.toInt(), 0xFF9FC7A0.toInt())
            MapId.MILITARY_BASE -> intArrayOf(0xFF59636A.toInt(), 0xFF8A969A.toInt(), 0xFF9AA7AE.toInt(), 0xFF3C596B.toInt(), 0xFFB2C5C9.toInt())
            MapId.BERMUDA -> intArrayOf(0xFF477B3B.toInt(), 0xFF6B9B53.toInt(), 0xFFB9D7E8.toInt(), 0xFF4C9ED8.toInt(), 0xFFC5E3F1.toInt())
            MapId.CYBER_ARENA -> intArrayOf(0xFF52616B.toInt(), 0xFF83949B.toInt(), 0xFF91A6B3.toInt(), 0xFF35566B.toInt(), 0xFFB0C8D1.toInt())
        }
        return base.copy(
            floorColor = palette[0].toLong() and 0xFFFFFFFFL,
            gridColor = palette[1].toLong() and 0xFFFFFFFFL,
            fogColor = palette[2].toLong() and 0xFFFFFFFFL,
            skyTopColor = palette[3].toLong() and 0xFFFFFFFFL,
            skyBottomColor = palette[4].toLong() and 0xFFFFFFFFL,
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


    /**
     * Tropical Battle Royale island: four named combat districts, a coastal road loop,
     * low-rise compounds, a harbor, an airfield and natural cover. Geometry remains
     * lightweight AABBs so the map can run on Android devices.
     */
    private fun bermuda(): MapGeometry {
        val half = 62f
        val grass = 0xFF477B3B
        val concrete = 0xFF858B88
        val roofA = 0xFFB85E45
        val roofB = 0xFF477D9B
        val trunk = 0xFF76502F
        val blocks = buildList {
            // Coastline, beaches and main paved road loop.
            add(AABB(0f, 0.05f, -59f, 59f, 0.12f, 2.8f, 0xFFE5D3A1))
            add(AABB(0f, 0.05f, 59f, 59f, 0.12f, 2.8f, 0xFFE5D3A1))
            add(AABB(-59f, 0.05f, 0f, 2.8f, 0.12f, 59f, 0xFFE5D3A1))
            add(AABB(59f, 0.05f, 0f, 2.8f, 0.12f, 59f, 0xFFE5D3A1))
            add(AABB(0f, 0.10f, -38f, 49f, 0.12f, 2.6f, 0xFF343B3D))
            add(AABB(0f, 0.10f, 38f, 49f, 0.12f, 2.6f, 0xFF343B3D))
            add(AABB(-38f, 0.10f, 0f, 2.6f, 0.12f, 49f, 0xFF343B3D))
            add(AABB(38f, 0.10f, 0f, 2.6f, 0.12f, 49f, 0xFF343B3D))
            // Clockwise central avenue markings.
            for (z in listOf(-38f, 38f)) for (x in listOf(-28f, -14f, 0f, 14f, 28f)) {
                add(AABB(x, 0.24f, z, 2.0f, 0.035f, 0.10f, 0xFFFFE7A3))
            }
            // Observatory hill and central landmark.
            add(AABB(0f, 0.55f, 0f, 14f, 0.55f, 12f, 0xFF5D8742))
            add(AABB(0f, 3.2f, 0f, 2.4f, 3.2f, 2.4f, 0xFFB8C3C6, 0xFFE5E7EB))
            add(AABB(0f, 7.0f, 0f, 0.28f, 4.4f, 0.28f, 0xFF475569))
            // Riverside / residential blocks: four compounds with alleys.
            val houses = listOf(
                Triple(-28f, -25f, roofA), Triple(-18f, -25f, roofB),
                Triple(22f, -25f, roofB), Triple(32f, -25f, roofA),
                Triple(-28f, 24f, roofB), Triple(-18f, 24f, roofA),
                Triple(22f, 24f, roofA), Triple(32f, 24f, roofB),
                Triple(-4f, -27f, roofA), Triple(8f, -27f, roofB),
                Triple(-4f, 27f, roofB), Triple(8f, 27f, roofA)
            )
            for ((x, z, roof) in houses) {
                add(AABB(x, 1.55f, z, 3.8f, 1.55f, 3.1f, 0xFFD7D2C4))
                add(AABB(x, 3.18f, z, 4.05f, 0.18f, 3.35f, roof))
                // Small doorway recess and side annex create readable silhouettes.
                add(AABB(x + 4.4f, 1.0f, z + 1.0f, 1.7f, 1.0f, 1.8f, 0xFFB9B4A8))
            }
            // Harbor and container yard, south-east.
            add(AABB(43f, 0.45f, 44f, 10f, 0.45f, 7f, 0xFF6C7779))
            for ((x, z, c) in listOf(Triple(35f, 40f, 0xFFB94B3D), Triple(46f, 40f, 0xFF3E7894), Triple(35f, 50f, 0xFFB68A3D), Triple(46f, 50f, 0xFF477D9B))) {
                add(AABB(x, 1.35f, z, 4.8f, 1.35f, 2.1f, c))
            }
            // Airfield and hangars, north-west.
            add(AABB(-43f, 0.12f, -43f, 12f, 0.10f, 8f, 0xFF565D60))
            add(AABB(-47f, 2.1f, -50f, 5.5f, 2.1f, 4.5f, 0xFF9CA3A4))
            add(AABB(-35f, 2.1f, -50f, 5.5f, 2.1f, 4.5f, 0xFF9CA3A4))
            // Hills and ridgelines to break long sightlines.
            for ((x, z, h) in listOf(Triple(-48f, 8f, 2.8f), Triple(48f, -8f, 3.4f), Triple(-8f, 48f, 2.6f), Triple(8f, -48f, 2.4f))) {
                add(AABB(x, h, z, 7.5f, h, 6.0f, 0xFF557C3C))
            }
            // Palm-tree trunks and broad low canopies as simple low-cost silhouettes.
            val palms = listOf(
                -50f to -30f, -48f to -18f, -50f to 18f, -48f to 32f,
                50f to -30f, 48f to -18f, 50f to 18f, 48f to 32f,
                -34f to 48f, -20f to 50f, 18f to 50f, 32f to 48f,
                -34f to -48f, -20f to -50f, 18f to -50f, 32f to -48f,
                -12f to -12f, 14f to 12f, -14f to 14f, 12f to -14f
            )
            palms.forEachIndexed { i, (x, z) ->
                add(AABB(x, 1.65f, z, 0.28f, 1.65f, 0.28f, trunk))
                add(AABB(x, 3.55f, z, 1.45f, 0.34f, 1.45f, if (i % 2 == 0) 0xFF2F8B50 else 0xFF3D9A56))
            }
            // Rocks and tactical cover near roads.
            for ((x, z) in listOf(-12f to -38f, 12f to -38f, -12f to 38f, 12f to 38f, -38f to -12f, 38f to 12f)) {
                add(AABB(x, 0.65f, z, 1.2f, 0.65f, 1.0f, 0xFF777B72))
            }
        }
        return MapGeometry(
            id = MapId.BERMUDA, halfSize = half,
            floorColor = grass, gridColor = 0xFF5D8B47, fogColor = 0xFFB9D7E8,
            skyTopColor = 0xFF4C9ED8, skyBottomColor = 0xFFC5E3F1, blocks = blocks,
            playerSpawns = listOf(Vec3(-42f, 0f, -40f), Vec3(-38f, 0f, -40f)),
            enemySpawns = listOf(Vec3(42f, 0f, 40f), Vec3(38f, 0f, 40f)),
            coverNodes = listOf(
                Vec3(-28f, 0f, -25f), Vec3(28f, 0f, -25f), Vec3(-28f, 0f, 24f),
                Vec3(28f, 0f, 24f), Vec3(0f, 0f, 0f), Vec3(43f, 0f, 44f),
                Vec3(-43f, 0f, -43f), Vec3(0f, 0f, 38f), Vec3(0f, 0f, -38f)
            ),
            lootSpawns = listOf(
                Vec3(-28f, 0f, -25f), Vec3(-18f, 0f, -25f), Vec3(22f, 0f, -25f),
                Vec3(32f, 0f, -25f), Vec3(-28f, 0f, 24f), Vec3(-18f, 0f, 24f),
                Vec3(22f, 0f, 24f), Vec3(32f, 0f, 24f), Vec3(43f, 0f, 44f),
                Vec3(-43f, 0f, -43f), Vec3(0f, 0f, 0f), Vec3(0f, 0f, 38f),
                Vec3(0f, 0f, -38f), Vec3(-12f, 0f, -12f), Vec3(12f, 0f, 12f),
                Vec3(-12f, 0f, 12f), Vec3(12f, 0f, -12f), Vec3(0f, 0f, 18f)
            ),
            vehicleSpawns = listOf(Vec3(-42f, 0f, -30f), Vec3(42f, 0f, 30f), Vec3(0f, 0f, 42f))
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
