package com.example.game

/**
 * Pure 3D visual geometry for the sunlit tropical Isla Bermuda map.
 * Replaces the old dark cyberpunk Neo City scene across ALL modes (including Battle Royale).
 * Matches MapDefinitions.bermudaMap() collision AABBs 1-to-1.
 */
internal object BermudaSceneBuilder {

    // Bright tropical daylight palette (inspired by Bermuda Island)
    private const val OCEAN_DEEP = 0xFF0A4D7A
    private const val OCEAN_SHALLOW = 0xFF1A94B8
    private const val BEACH_SAND = 0xFFE5C88B
    private const val BEACH_WET = 0xFFCDB073
    private const val GRASS_MAIN = 0xFF4C8C42
    private const val GRASS_LIGHT = 0xFF5FA34E
    private const val GRASS_HILL = 0xFF3E7838
    private const val DIRT_PATH = 0xFFA6855D
    private const val ROCK_GRAY = 0xFF6B7280
    private const val ROCK_DARK = 0xFF4B5563

    private const val ASPHALT = 0xFF333942
    private const val SIDEWALK = 0xFF9CA3AF
    private const val ROAD_WHITE = 0xFFF3F4F6
    private const val ROAD_YELLOW = 0xFFFBBF24

    private const val STUCCO_CREAM = 0xFFEAE2CE
    private const val STUCCO_WARM = 0xFFE4C9A4
    private const val STUCCO_CORAL = 0xFFD98E73
    private const val STUCCO_SAGE = 0xFF9CB8A6
    private const val CONCRETE = 0xFF94A3B8
    private const val CONCRETE_DARK = 0xFF64748B
    private const val ROOF_TERRACOTTA = 0xFFB8523A
    private const val ROOF_SLATE = 0xFF3B4859
    private const val WINDOW_GLASS = 0xFF60A5FA
    private const val WINDOW_DARK = 0xFF1E3A5F

    private const val STEEL_BLUE = 0xFF1D4E89
    private const val STEEL_RED = 0xFFB91C1C
    private const val STEEL_YELLOW = 0xFFF59E0B
    private const val STEEL_GREEN = 0xFF15803D
    private const val STEEL_GRAY = 0xFF475569
    private const val WOOD_BROWN = 0xFF7C4D2B
    private const val WOOD_DECK = 0xFF9C6B3B

    private const val TREE_TRUNK = 0xFF6B4423
    private const val LEAF_DARK = 0xFF2D6A32
    private const val LEAF_MID = 0xFF3F8C3F
    private const val LEAF_BRIGHT = 0xFF56AD4B

    private const val SKY_ZENITH = 0xFF2B7CD3
    private const val SKY_MID = 0xFF5DA9E9
    private const val SKY_HORIZON = 0xFFC6E6FA
    private const val SUN_GOLD = 0xFFFFF3B0
    private const val CLOUD_WHITE = 0xFFF1F5F9
    private const val BEACON_RED = 0xFFEF4444
    private const val WHITE_TRIM = 0xFFF8FAFC

    fun build(halfSize: Float): NeoCityGeometry {
        val boxes = ArrayList<CityBox>(360)
        val cylinders = ArrayList<CityCylinder>(64)
        val spheres = ArrayList<CitySphere>(56)

        addOceanBeachAndTerrain(boxes, halfSize)
        addRoadsAndBridges(boxes, halfSize)
        addPeakMountainAndRadioTower(boxes, cylinders, spheres)
        addClockTowerAndCity(boxes, cylinders)
        addFactoryAndIndustrialPort(boxes, cylinders)
        addBeachResortAndPier(boxes, cylinders)
        addMillOutpost(boxes, cylinders)
        addTacticalBunkers(boxes)
        addTreesAndVegetation(boxes, cylinders, spheres, halfSize)
        addCoastalSeawallAndRocks(boxes, cylinders, halfSize)
        addDaytimeSkyAndClouds(boxes, spheres)

        return NeoCityGeometry(boxes, cylinders, spheres)
    }

    private fun addOceanBeachAndTerrain(boxes: MutableList<CityBox>, hs: Float) {
        val oceanSpan = hs * 4.6f
        // Vast deep ocean surrounding the island
        boxes += CityBox(0f, -0.50f, 0f, oceanSpan, 0.30f, oceanSpan, OCEAN_DEEP, metallic = 0.08f, roughness = 0.30f)
        // Shallow turquoise water apron around the island
        boxes += CityBox(0f, -0.34f, 0f, hs * 2.48f, 0.14f, hs * 2.48f, OCEAN_SHALLOW, metallic = 0.05f, roughness = 0.35f)
        // Damp shoreline sand border
        boxes += CityBox(0f, -0.22f, 0f, hs * 2.16f, 0.16f, hs * 2.16f, BEACH_WET, metallic = 0.0f, roughness = 0.92f)
        // Warm golden sandy beach layer
        boxes += CityBox(0f, -0.14f, 0f, hs * 2.08f, 0.16f, hs * 2.08f, BEACH_SAND, metallic = 0.0f, roughness = 0.90f)
        // Main lush green island landmass
        boxes += CityBox(0f, -0.05f, 0f, hs * 1.82f, 0.10f, hs * 1.82f, GRASS_MAIN, metallic = 0.0f, roughness = 0.95f)
        // Lighter central meadow patches for natural terrain variety
        boxes += CityBox(-20f, -0.03f, -18f, 44f, 0.08f, 42f, GRASS_LIGHT, metallic = 0.0f, roughness = 0.95f)
        boxes += CityBox(22f, -0.03f, 20f, 42f, 0.08f, 40f, CONCRETE_DARK, metallic = 0.05f, roughness = 0.88f) // Port concrete pad
        boxes += CityBox(-24f, -0.025f, 26f, 42f, 0.07f, 36f, BEACH_SAND, metallic = 0.0f, roughness = 0.92f) // South-West sandy beach cove
        boxes += CityBox(26f, -0.03f, -24f, 36f, 0.08f, 36f, GRASS_HILL, metallic = 0.0f, roughness = 0.95f) // North-East hills base
        // Central dirt plaza/crossroads clearing
        boxes += CityBox(0f, -0.002f, 0f, 20f, 0.04f, 20f, DIRT_PATH, metallic = 0.0f, roughness = 0.92f)
        boxes += CityBox(0f, 0.005f, 0f, 12f, 0.03f, 12f, GRASS_LIGHT, metallic = 0.0f, roughness = 0.95f)
        // Decorative blue river channel passing beneath the South & East bridges
        boxes += CityBox(4f, -0.02f, 44f, 8.5f, 0.08f, 40f, OCEAN_SHALLOW, metallic = 0.12f, roughness = 0.28f)
        boxes += CityBox(46f, -0.02f, -4f, 36f, 0.08f, 8.0f, OCEAN_SHALLOW, metallic = 0.12f, roughness = 0.28f)
    }

    private fun addRoadsAndBridges(boxes: MutableList<CityBox>, hs: Float) {
        // Main asphalt ring road around (±24) connecting all 4 island districts
        val roadY = 0.03f
        val lineY = 0.055f
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(0f, roadY, sign * 24f, 54f, 0.06f, 6.4f, ASPHALT, roughness = 0.85f)
            boxes += CityBox(sign * 24f, roadY, 0f, 6.4f, 0.06f, 54f, ASPHALT, roughness = 0.85f)
            // Dashed center road markings
            for (d in listOf(-20f, -12f, -4f, 4f, 12f, 20f)) {
                boxes += CityBox(d, lineY, sign * 24f, 3.2f, 0.02f, 0.24f, ROAD_WHITE, unlit = true, detailOnly = true)
                boxes += CityBox(sign * 24f, lineY, d, 0.24f, 0.02f, 3.2f, ROAD_WHITE, unlit = true, detailOnly = true)
            }
        }
        // Central connecting avenues (North-South toward Peak, East-West to Coast)
        boxes += CityBox(0f, roadY, 0f, 5.6f, 0.06f, hs * 1.50f, ASPHALT, roughness = 0.85f)
        boxes += CityBox(0f, roadY, 0f, hs * 1.50f, 0.06f, 5.6f, ASPHALT, roughness = 0.85f)
        for (d in listOf(-38f, -30f, -16f, -8f, 8f, 16f, 30f, 38f)) {
            boxes += CityBox(0f, lineY, d, 0.22f, 0.02f, 2.8f, ROAD_YELLOW, unlit = true, detailOnly = true)
            boxes += CityBox(d, lineY, 0f, 2.8f, 0.02f, 0.22f, ROAD_YELLOW, unlit = true, detailOnly = true)
        }

        // South Bridge over coastal river channel (x = 4, z = 34)
        addCoastalBridge(boxes, cx = 4f, cz = 36f, alongX = true, span = 14f)
        // East Bridge over coastal inlet (x = 44, z = -4)
        addCoastalBridge(boxes, cx = 46f, cz = -4f, alongX = false, span = 14f)
    }

    private fun addCoastalBridge(boxes: MutableList<CityBox>, cx: Float, cz: Float, alongX: Boolean, span: Float) {
        val sx = if (alongX) span else 5.8f
        val sz = if (alongX) 5.8f else span
        boxes += CityBox(cx, 0.14f, cz, sx, 0.28f, sz, CONCRETE, roughness = 0.80f)
        for (side in listOf(-1f, 1f)) {
            val ox = if (alongX) 0f else side * 2.8f
            val oz = if (alongX) side * 2.8f else 0f
            val rx = if (alongX) span else 0.28f
            val rz = if (alongX) 0.28f else span
            boxes += CityBox(cx + ox, 0.95f, cz + oz, rx, 0.85f, rz, STEEL_RED, metallic = 0.25f)
            boxes += CityBox(cx + ox, 1.42f, cz + oz, rx, 0.16f, rz, WHITE_TRIM, unlit = true, detailOnly = true)
            // Bridge corner truss posts
            for (end in listOf(-1f, 1f)) {
                val px = cx + ox + (if (alongX) end * (span * 0.44f) else 0f)
                val pz = cz + oz + (if (alongX) 0f else end * (span * 0.44f))
                boxes += CityBox(px, 2.2f, pz, 0.42f, 4.0f, 0.42f, STEEL_GRAY, metallic = 0.35f)
            }
        }
    }

    private fun addPeakMountainAndRadioTower(
        boxes: MutableList<CityBox>,
        cylinders: MutableList<CityCylinder>,
        spheres: MutableList<CitySphere>
    ) {
        // Exact collision AABB: (0, 3.5, -48), hx=12, hy=3.5, hz=10 -> 24 x 7 x 20
        val mx = 0f
        val mz = -48f
        // Rocky cliff core
        boxes += CityBox(mx, 3.0f, mz, 24.0f, 6.0f, 20.0f, ROCK_GRAY, roughness = 0.92f)
        // Grassy plateau crown
        boxes += CityBox(mx, 6.5f, mz, 24.4f, 1.0f, 20.4f, GRASS_HILL, roughness = 0.95f)
        // Stepped upper ridge on Peak
        boxes += CityBox(mx, 7.6f, mz, 14.0f, 1.4f, 11.0f, GRASS_LIGHT, roughness = 0.92f)
        // Concrete compound pad on summit
        boxes += CityBox(mx, 8.35f, mz, 8.0f, 0.3f, 8.0f, CONCRETE, roughness = 0.85f)

        // Radio tower base matching AABB(0, 9.5, -48, 2.2, 6.0, 2.2)
        boxes += CityBox(mx, 10.6f, mz, 4.4f, 5.2f, 4.4f, STUCCO_CREAM, roughness = 0.78f)
        boxes += CityBox(mx, 13.4f, mz, 4.8f, 0.55f, 4.8f, STEEL_RED, roughness = 0.55f)
        // Windows on radio control house
        for (sz in listOf(-2.24f, 2.24f)) {
            boxes += CityBox(mx, 10.8f, mz + sz, 2.6f, 1.2f, 0.08f, WINDOW_DARK, detailOnly = true)
        }

        // Tall Telecommunications Antenna Spire matching AABB(0, 16.5, -48, 0.5, 5.5, 0.5)
        cylinders += CityCylinder(mx, 17.5f, mz, radius = 0.42f, height = 9.0f, color = STEEL_RED, metallic = 0.35f)
        cylinders += CityCylinder(mx, 20.0f, mz, radius = 0.32f, height = 4.0f, color = WHITE_TRIM, metallic = 0.30f)
        // Crossbar dish arms
        boxes += CityBox(mx, 18.8f, mz, 4.2f, 0.22f, 0.22f, WHITE_TRIM, metallic = 0.3f)
        boxes += CityBox(mx, 20.6f, mz, 2.8f, 0.20f, 0.20f, STEEL_RED, metallic = 0.3f)
        // Red aviation beacon light at top
        spheres += CitySphere(mx, 22.3f, mz, radius = 0.55f, color = BEACON_RED)

        // Scenic flanking green hills outside collision zone
        boxes += CityBox(-28f, 2.4f, -54f, 18f, 4.8f, 10f, GRASS_HILL, roughness = 0.95f)
        boxes += CityBox(28f, 2.8f, -54f, 20f, 5.6f, 12f, ROCK_DARK, roughness = 0.94f)
        boxes += CityBox(28f, 5.9f, -54f, 19f, 1.0f, 11f, GRASS_MAIN, roughness = 0.95f)
    }

    private fun addClockTowerAndCity(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Sidewalk plaza under City NW district (below asphalt roads at +0.06m)
        boxes += CityBox(-29f, 0.012f, -26f, 29f, 0.024f, 28f, SIDEWALK, roughness = 0.85f)

        // Iconic Clock Tower matching AABB(-36, 5.0, -32, 6.0, 5.0, 6.0)
        val cx = -36f
        val cz = -32f
        boxes += CityBox(cx, 5.0f, cz, 12.0f, 10.0f, 12.0f, STUCCO_WARM, roughness = 0.82f)
        boxes += CityBox(cx, 0.9f, cz, 12.3f, 1.8f, 12.3f, CONCRETE_DARK, roughness = 0.86f)
        // Terracotta roof cornice
        boxes += CityBox(cx, 10.2f, cz, 12.8f, 0.55f, 12.8f, ROOF_TERRACOTTA, roughness = 0.72f)
        // Windows along Clock Tower facade
        for (wy in listOf(3.8f, 7.2f)) {
            for (sz in listOf(-6.06f, 6.06f)) {
                boxes += CityBox(cx - 2.6f, wy, cz + sz, 2.0f, 1.8f, 0.10f, WINDOW_DARK)
                boxes += CityBox(cx + 2.6f, wy, cz + sz, 2.0f, 1.8f, 0.10f, WINDOW_DARK)
            }
            for (sx in listOf(-6.06f, 6.06f)) {
                boxes += CityBox(cx + sx, wy, cz - 2.6f, 0.10f, 1.8f, 2.0f, WINDOW_DARK)
                boxes += CityBox(cx + sx, wy, cz + 2.6f, 0.10f, 1.8f, 2.0f, WINDOW_DARK)
            }
        }
        // Clock Tower belfry matching AABB(-36, 11.2, -32, 1.6, 1.2, 1.6)
        boxes += CityBox(cx, 11.8f, cz, 3.6f, 3.2f, 3.6f, STUCCO_CREAM, roughness = 0.80f)
        // Bright clock faces on all 4 sides
        for (sz in listOf(-1.84f, 1.84f)) {
            boxes += CityBox(cx, 12.1f, cz + sz, 1.9f, 1.9f, 0.08f, WHITE_TRIM, unlit = true)
            boxes += CityBox(cx, 12.1f, cz + sz * 1.03f, 0.2f, 0.85f, 0.08f, ROCK_DARK, unlit = true)
        }
        for (sx in listOf(-1.84f, 1.84f)) {
            boxes += CityBox(cx + sx, 12.1f, cz, 0.08f, 1.9f, 1.9f, WHITE_TRIM, unlit = true)
        }
        // Pitched stepped clock tower roof & spire
        boxes += CityBox(cx, 13.7f, cz, 4.2f, 0.7f, 4.2f, ROOF_TERRACOTTA, roughness = 0.70f)
        boxes += CityBox(cx, 14.4f, cz, 2.6f, 0.7f, 2.6f, ROOF_TERRACOTTA, roughness = 0.70f)
        cylinders += CityCylinder(cx, 16.0f, cz, radius = 0.18f, height = 3.0f, color = STEEL_GRAY, metallic = 0.4f)

        // Residential Building 1 matching AABB(-22, 4.0, -32, 4.5, 4.0, 4.5)
        addCityHouse(boxes, -22f, -32f, 9.0f, 8.0f, 9.0f, STUCCO_CREAM, ROOF_TERRACOTTA)
        // Residential Building 2 matching AABB(-36, 3.5, -14, 4.5, 3.5, 4.0)
        addCityHouse(boxes, -36f, -14f, 9.0f, 7.0f, 8.0f, STUCCO_CORAL, ROOF_SLATE)
        // City Shop Building 3 matching AABB(-18, 3.0, -48, 4.8, 3.0, 3.8)
        addCityHouse(boxes, -18f, -48f, 9.6f, 6.0f, 7.6f, STUCCO_SAGE, ROOF_TERRACOTTA)
    }

    private fun addCityHouse(
        boxes: MutableList<CityBox>,
        cx: Float,
        cz: Float,
        w: Float,
        h: Float,
        d: Float,
        wallColor: Long,
        roofColor: Long
    ) {
        boxes += CityBox(cx, h * 0.5f, cz, w, h, d, wallColor, roughness = 0.85f)
        // Ground-floor stone trim
        boxes += CityBox(cx, 0.45f, cz, w + 0.16f, 0.9f, d + 0.16f, CONCRETE_DARK, roughness = 0.88f)
        // Stepped tiled roof overhang
        boxes += CityBox(cx, h + 0.25f, cz, w + 0.8f, 0.5f, d + 0.8f, roofColor, roughness = 0.72f)
        boxes += CityBox(cx, h + 0.75f, cz, w * 0.72f, 0.55f, d * 0.72f, roofColor, roughness = 0.72f)
        // Windows on front/back & sides
        val floors = if (h >= 7.5f) listOf(2.6f, 5.6f) else listOf(2.8f)
        for (wy in floors) {
            for (sz in listOf(-(d * 0.5f + 0.05f), d * 0.5f + 0.05f)) {
                boxes += CityBox(cx - w * 0.24f, wy, cz + sz, 1.5f, 1.3f, 0.08f, WINDOW_GLASS, metallic = 0.35f, roughness = 0.25f)
                boxes += CityBox(cx + w * 0.24f, wy, cz + sz, 1.5f, 1.3f, 0.08f, WINDOW_GLASS, metallic = 0.35f, roughness = 0.25f)
            }
            for (sx in listOf(-(w * 0.5f + 0.05f), w * 0.5f + 0.05f)) {
                boxes += CityBox(cx + sx, wy, cz, 0.08f, 1.3f, 2.2f, WINDOW_DARK, detailOnly = true)
            }
        }
    }

    private fun addFactoryAndIndustrialPort(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Main Factory Warehouse matching AABB(36, 4.5, 36, 8.5, 4.5, 6.5) -> 17 x 9 x 13
        boxes += CityBox(36f, 4.5f, 36f, 17.0f, 9.0f, 13.0f, CONCRETE, metallic = 0.18f, roughness = 0.65f)
        boxes += CityBox(36f, 9.25f, 36f, 17.6f, 0.5f, 13.6f, ROOF_SLATE, metallic = 0.25f, roughness = 0.55f)
        // Yellow industrial hazard band
        boxes += CityBox(36f, 2.4f, 36f, 17.18f, 0.55f, 13.18f, STEEL_YELLOW, roughness = 0.60f)
        // Factory loading dock bay door facing center
        boxes += CityBox(27.45f, 2.2f, 36f, 0.15f, 4.4f, 5.2f, STEEL_GRAY, metallic = 0.3f)
        // Rooftop skylight vents
        for (ox in listOf(-4f, 4f)) {
            boxes += CityBox(36f + ox, 9.8f, 36f, 3.2f, 0.7f, 6.5f, CONCRETE_DARK, detailOnly = true)
        }

        // Stacked Maritime Shipping Containers matching exact AABBs
        addShippingContainer(boxes, 22f, 2.0f, 42f, 6.4f, 4.0f, 4.0f, STEEL_BLUE)
        addShippingContainer(boxes, 28f, 2.0f, 48f, 6.4f, 4.0f, 4.0f, STEEL_RED)
        // Decorative upper container on top of blue container (no extra horizontal collision needed)
        addShippingContainer(boxes, 22f, 5.2f, 42f, 6.2f, 2.4f, 3.8f, STEEL_GREEN)

        // Port Dock Office / Crane Base matching AABB(44, 3.0, 20, 3.5, 3.0, 4.5)
        boxes += CityBox(44f, 3.0f, 20f, 7.0f, 6.0f, 9.0f, CONCRETE_DARK, roughness = 0.78f)
        boxes += CityBox(44f, 6.2f, 20f, 7.3f, 0.4f, 9.3f, STEEL_YELLOW, roughness = 0.58f)
        // Industrial Port Gantry Crane rising beside the dock
        boxes += CityBox(44f, 11.5f, 20f, 1.8f, 10.5f, 1.8f, STEEL_YELLOW, metallic = 0.35f, roughness = 0.45f)
        boxes += CityBox(44f, 16.5f, 20f, 16.0f, 1.2f, 2.2f, STEEL_YELLOW, metallic = 0.35f, roughness = 0.45f)
        boxes += CityBox(37.5f, 15.8f, 20f, 2.2f, 1.6f, 2.4f, STEEL_RED, detailOnly = true)

        // Industrial fuel silos (cylinders) beside factory wall
        cylinders += CityCylinder(46.5f, 4.2f, 44f, radius = 2.4f, height = 8.4f, color = WHITE_TRIM, metallic = 0.25f, roughness = 0.45f)
        cylinders += CityCylinder(46.5f, 6.4f, 44f, radius = 2.48f, height = 0.8f, color = STEEL_RED, unlit = true)
    }

    private fun addShippingContainer(
        boxes: MutableList<CityBox>,
        cx: Float,
        cy: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        color: Long
    ) {
        boxes += CityBox(cx, cy, cz, sx, sy, sz, color, metallic = 0.28f, roughness = 0.55f)
        boxes += CityBox(cx, cy + sy * 0.5f + 0.05f, cz, sx + 0.08f, 0.12f, sz + 0.08f, CONCRETE_DARK, detailOnly = true)
        boxes += CityBox(cx, cy, cz, sx + 0.06f, 0.26f, sz + 0.06f, WHITE_TRIM, unlit = true, detailOnly = true)
    }

    private fun addBeachResortAndPier(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Beach Resort Villa matching AABB(-36, 2.2, 36, 8.0, 2.2, 7.0) -> 16 x 4.4 x 14
        boxes += CityBox(-36f, 2.2f, 36f, 16.0f, 4.4f, 14.0f, STUCCO_CREAM, roughness = 0.82f)
        boxes += CityBox(-36f, 4.6f, 36f, 17.2f, 0.55f, 15.2f, ROOF_TERRACOTTA, roughness = 0.72f)
        boxes += CityBox(-36f, 5.2f, 36f, 12.0f, 0.75f, 10.0f, STUCCO_WARM, roughness = 0.80f)
        boxes += CityBox(-36f, 5.7f, 36f, 12.6f, 0.45f, 10.6f, ROOF_TERRACOTTA, roughness = 0.72f)
        // Turquoise resort pool deck trim & wide sea-facing windows
        boxes += CityBox(-36f, 2.3f, 28.94f, 10.0f, 2.0f, 0.12f, WINDOW_GLASS, metallic = 0.4f, roughness = 0.25f)
        boxes += CityBox(-36f, 0.05f, 24.5f, 10.5f, 0.10f, 5.5f, OCEAN_SHALLOW, metallic = 0.15f, roughness = 0.25f) // Pool water

        // Wooden pier extending out onto the South-West beach edge
        boxes += CityBox(-48f, 0.22f, 52f, 5.2f, 0.22f, 16.0f, WOOD_DECK, roughness = 0.88f)
        for (pz in listOf(45f, 52f, 59f)) {
            cylinders += CityCylinder(-50.2f, 0.1f, pz, radius = 0.28f, height = 1.4f, color = WOOD_BROWN)
            cylinders += CityCylinder(-45.8f, 0.1f, pz, radius = 0.28f, height = 1.4f, color = WOOD_BROWN)
        }

        // Colorful beach umbrellas on the golden sand
        val umbrellas = listOf(
            Triple(-22f, 44f, STEEL_RED),
            Triple(-16f, 48f, OCEAN_SHALLOW),
            Triple(-24f, 52f, STEEL_YELLOW)
        )
        for ((ux, uz, col) in umbrellas) {
            cylinders += CityCylinder(ux, 1.2f, uz, radius = 0.12f, height = 2.4f, color = WHITE_TRIM)
            cylinders += CityCylinder(ux, 2.4f, uz, radius = 1.85f, height = 0.35f, color = col)
        }
    }

    private fun addMillOutpost(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Mill Warehouse matching AABB(38, 3.5, -32, 7.5, 3.5, 5.5) -> 15 x 7 x 11
        boxes += CityBox(38f, 3.5f, -32f, 15.0f, 7.0f, 11.0f, STUCCO_WARM, roughness = 0.85f)
        boxes += CityBox(38f, 7.2f, -32f, 15.8f, 0.55f, 11.8f, ROOF_TERRACOTTA, roughness = 0.72f)
        boxes += CityBox(38f, 1.8f, -26.44f, 5.0f, 3.6f, 0.12f, WOOD_BROWN)
        // Watchtower matching AABB(24, 4.5, -36, 2.4, 4.5, 2.4) -> 4.8 x 9 x 4.8
        boxes += CityBox(24f, 4.5f, -36f, 4.8f, 9.0f, 4.8f, CONCRETE, roughness = 0.82f)
        boxes += CityBox(24f, 9.2f, -36f, 5.6f, 0.5f, 5.6f, ROOF_SLATE, roughness = 0.65f)
        cylinders += CityCylinder(24f, 11.2f, -36f, radius = 0.16f, height = 3.5f, color = STEEL_GRAY)
    }

    private fun addTacticalBunkers(boxes: MutableList<CityBox>) {
        // Exact AABBs: (±14, 1.5, ±14), hx=2.2, hy=1.5, hz=2.2 -> 4.4 x 3.0 x 4.4
        val bunkers = listOf(
            Pair(-14f, -14f), Pair(14f, -14f),
            Pair(-14f,  14f), Pair(14f,  14f)
        )
        for ((bx, bz) in bunkers) {
            boxes += CityBox(bx, 1.25f, bz, 4.4f, 2.5f, 4.4f, CONCRETE, roughness = 0.86f)
            boxes += CityBox(bx, 2.65f, bz, 4.6f, 0.45f, 4.6f, CONCRETE_DARK, roughness = 0.82f)
            boxes += CityBox(bx, 0.55f, bz, 4.52f, 0.70f, 4.52f, DIRT_PATH, roughness = 0.92f)
            // Small military roof vent / crate detail
            boxes += CityBox(bx, 3.05f, bz, 1.6f, 0.42f, 1.6f, STEEL_GREEN, detailOnly = true)
        }
    }

    private fun addTreesAndVegetation(
        boxes: MutableList<CityBox>,
        cylinders: MutableList<CityCylinder>,
        spheres: MutableList<CitySphere>,
        hs: Float
    ) {
        // Collidable trees matching MapDefinitions.kt exactly: (±16, ±28) and (±26, ±26)
        val mainTrees = listOf(
            Pair(-16f, -28f), Pair(16f, -28f), Pair(-16f, 28f), Pair(16f, 28f),
            Pair(-26f, -26f), Pair(26f, -26f), Pair(-26f, 26f), Pair(26f, 26f)
        )
        mainTrees.forEachIndexed { idx, (tx, tz) ->
            cylinders += CityCylinder(tx, 2.2f, tz, radius = 0.52f, height = 4.4f, color = TREE_TRUNK, roughness = 0.95f)
            val c1 = if (idx % 2 == 0) LEAF_MID else LEAF_DARK
            val c2 = if (idx % 2 == 0) LEAF_BRIGHT else LEAF_MID
            spheres += CitySphere(tx, 5.2f, tz, radius = 2.35f, color = c1, unlit = false)
            spheres += CitySphere(tx + 0.9f, 4.6f, tz - 0.6f, radius = 1.65f, color = c2, unlit = false)
            spheres += CitySphere(tx - 0.8f, 4.8f, tz + 0.7f, radius = 1.55f, color = LEAF_DARK, unlit = false)
        }

        // Additional scenic coastal & hillside trees around outer rim
        val extraTrees = listOf(
            Pair(-48f, -48f), Pair(-52f, -12f), Pair(-50f, 14f), Pair(-48f, 46f),
            Pair(48f, -46f), Pair(52f, -16f), Pair(52f, 4f), Pair(50f, 46f),
            Pair(-8f, 46f), Pair(12f, 50f), Pair(-12f, -52f), Pair(14f, -50f),
            Pair(-44f, 6f), Pair(40f, -14f), Pair(-6f, 34f), Pair(10f, -34f)
        )
        extraTrees.forEachIndexed { idx, (tx, tz) ->
            if (tx > -hs && tx < hs && tz > -hs && tz < hs) {
                cylinders += CityCylinder(tx, 1.9f, tz, radius = 0.38f, height = 3.8f, color = TREE_TRUNK, roughness = 0.95f)
                spheres += CitySphere(tx, 4.4f, tz, radius = 1.95f, color = if (idx % 2 == 0) LEAF_BRIGHT else LEAF_MID, unlit = false)
            }
        }
        // Subtle green grass tufts near central bunker corners for lush depth
        for ((bx, bz) in listOf(Pair(-9f, -18f), Pair(9f, -18f), Pair(-9f, 18f), Pair(9f, 18f))) {
            boxes += CityBox(bx, 0.25f, bz, 1.1f, 0.5f, 1.1f, LEAF_DARK, roughness = 0.95f, detailOnly = true)
        }
    }

    private fun addCoastalSeawallAndRocks(
        boxes: MutableList<CityBox>,
        cylinders: MutableList<CityCylinder>,
        hs: Float
    ) {
        // Low scenic seawall matching perimeter collision boundary (players stay inside island)
        val t = 1.4f
        val full = hs + t * 2f
        val w = full * 2f
        val d = t * 2f
        for (sign in listOf(-1f, 1f)) {
            val zPos = sign * (hs + t)
            val xPos = sign * (hs + t)
            boxes += CityBox(0f, 1.1f, zPos, w, 2.2f, d, ROCK_GRAY, roughness = 0.94f)
            boxes += CityBox(0f, 2.3f, zPos, w, 0.25f, d + 0.16f, BEACH_SAND, roughness = 0.92f)
            boxes += CityBox(xPos, 1.1f, 0f, d, 2.2f, w, ROCK_GRAY, roughness = 0.94f)
            boxes += CityBox(xPos, 2.3f, 0f, d + 0.16f, 0.25f, w, BEACH_SAND, roughness = 0.92f)
        }
        // Coastal boulders & floating red ocean buoys outside the island
        val rocks = listOf(
            Pair(-72f, -40f), Pair(-74f, 18f), Pair(72f, -24f), Pair(74f, 34f),
            Pair(-28f, 74f), Pair(22f, 72f), Pair(-18f, -74f), Pair(32f, -72f)
        )
        for ((rx, rz) in rocks) {
            boxes += CityBox(rx, 1.2f, rz, 5.2f, 2.8f, 4.4f, ROCK_DARK, roughness = 0.95f)
            cylinders += CityCylinder(rx + 6f, 0.4f, rz + 4f, radius = 0.55f, height = 1.2f, color = BEACON_RED)
        }
    }

    private fun addDaytimeSkyAndClouds(boxes: MutableList<CityBox>, spheres: MutableList<CitySphere>) {
        // Bright tropical daytime sky dome surrounding the entire ocean horizon
        val r = 148f
        val span = r * 2.15f
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(0f, 22f, sign * r, span, 48f, 1.5f, SKY_HORIZON, unlit = true)
            boxes += CityBox(sign * r, 22f, 0f, 1.5f, 48f, span, SKY_HORIZON, unlit = true)
            boxes += CityBox(0f, 64f, sign * r, span, 46f, 1.5f, SKY_MID, unlit = true)
            boxes += CityBox(sign * r, 64f, 0f, 1.5f, 46f, span, SKY_MID, unlit = true)
        }
        // Bright blue zenith sky ceiling
        boxes += CityBox(0f, 88f, 0f, span, 1.5f, span, SKY_ZENITH, unlit = true)

        // Bright tropical sun high in the sky
        spheres += CitySphere(66f, 68f, -120f, radius = 12f, color = SUN_GOLD)

        // Soft low-poly clouds floating far overhead
        val clouds = listOf(
            Vec3(-48f, 66f, -52f),
            Vec3(38f, 70f, -36f),
            Vec3(-24f, 72f, 48f),
            Vec3(52f, 68f, 42f),
            Vec3(4f, 74f, 10f)
        )
        for (cl in clouds) {
            spheres += CitySphere(cl.x, cl.y, cl.z, radius = 7.5f, color = CLOUD_WHITE)
            spheres += CitySphere(cl.x + 6.5f, cl.y - 1.0f, cl.z + 1.5f, radius = 5.5f, color = CLOUD_WHITE)
            spheres += CitySphere(cl.x - 6.0f, cl.y - 1.2f, cl.z - 1.0f, radius = 5.2f, color = CLOUD_WHITE)
        }
    }
}
