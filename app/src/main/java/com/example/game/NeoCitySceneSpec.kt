package com.example.game

internal data class CityBox(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val color: Long,
    val unlit: Boolean = false,
    val metallic: Float = 0.14f,
    val roughness: Float = 0.58f,
    val detailOnly: Boolean = false
)

internal data class CityCylinder(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val height: Float,
    val color: Long,
    val rotZDeg: Float = 0f,
    val unlit: Boolean = false,
    val metallic: Float = 0.25f,
    val roughness: Float = 0.45f
)

internal data class CitySphere(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val color: Long,
    val unlit: Boolean = true
)

internal class NeoCityGeometry(
    val boxes: List<CityBox>,
    val cylinders: List<CityCylinder>,
    val spheres: List<CitySphere>
)

/**
 * Pure visual dressing for MapId.NEON_CITY.
 * Matches existing MapDefinitions.neonCity() AABB footprints exactly —
 * zero changes to map size, collisions, spawns, bots, weapons, or controls.
 */
internal object NeoCitySceneBuilder {

    // Palette tuned for crisp cyberpunk contrast and high character readability
    private const val ASPHALT_BASE = 0xFF232C40
    private const val ASPHALT_ROAD = 0xFF1A2233
    private const val SIDEWALK = 0xFF3A465C
    private const val CURB_LIGHT = 0xFF56657E
    private const val PLAZA_TILE = 0xFF2E3B54
    private const val LINE_YELLOW = 0xFFFACC15
    private const val LINE_WHITE = 0xFFE2E8F0

    private const val BLDG_DARK = 0xFF202A42
    private const val BLDG_MID = 0xFF273452
    private const val BLDG_SLATE = 0xFF2E3D5E
    private const val BLDG_TRIM_DARK = 0xFF151C2E
    private const val GLASS_DARK = 0xFF162038

    private const val NEON_CYAN = 0xFF00E5FF
    private const val NEON_PINK = 0xFFFF2A85
    private const val NEON_VIOLET = 0xFFA855F7
    private const val NEON_AMBER = 0xFFFBBF24
    private const val WIN_CYAN = 0xFF7DD3FC
    private const val WIN_WARM = 0xFFFDE68A
    private const val WIN_VIOLET = 0xFFD8B4FE

    private const val WALL_CONCRETE = 0xFF39465C
    private const val CRATE_WOOD = 0xFF6B5335
    private const val CRATE_METAL = 0xFF475569
    private const val BARREL_RED = 0xFFB91C1C
    private const val BARREL_TEAL = 0xFF0E7490
    private const val BARREL_AMBER = 0xFFB45309
    private const val TIRE_DARK = 0xFF111622

    private const val SKY_TOP = 0xFF1A2450
    private const val SKY_MID = 0xFF2A2B66
    private const val SKY_HORIZON = 0xFF4F3478

    fun build(halfSize: Float): NeoCityGeometry {
        val boxes = ArrayList<CityBox>(360)
        val cylinders = ArrayList<CityCylinder>(28)
        val spheres = ArrayList<CitySphere>(4)

        addGroundStreetsAndSidewalks(boxes, halfSize)
        addCornerSkyscrapers(boxes)
        addMidArenaDoorwayWalls(boxes)
        addCentralMonument(boxes)
        addCyberCars(boxes, cylinders)
        addBarricadeWalls(boxes)
        addCargoDepotsAndBarrels(boxes, cylinders)
        addSkybridges(boxes)
        addPerimeterMegacityWalls(boxes, halfSize)
        addDistantSkyline(boxes, halfSize)
        addNightSkyAndMoon(boxes, spheres)

        return NeoCityGeometry(boxes, cylinders, spheres)
    }

    private fun addGroundStreetsAndSidewalks(boxes: MutableList<CityBox>, hs: Float) {
        val full = hs * 2f + 14f

        // Base city ground slab (lighter matte slate so dark characters stand out cleanly)
        boxes += CityBox(0f, -0.25f, 0f, full, 0.50f, full, ASPHALT_BASE, roughness = 0.85f, metallic = 0.04f)

        // Main North-South & East-West avenues (12m wide asphalt)
        boxes += CityBox(0f, 0.008f, 0f, 12.0f, 0.016f, hs * 2f, ASPHALT_ROAD, roughness = 0.78f, metallic = 0.05f)
        boxes += CityBox(0f, 0.008f, 0f, hs * 2f, 0.016f, 12.0f, ASPHALT_ROAD, roughness = 0.78f, metallic = 0.05f)

        // Outer ring streets around building quadrants
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(sign * 34f, 0.007f, 0f, 6.2f, 0.014f, hs * 2f, ASPHALT_ROAD, roughness = 0.78f, metallic = 0.05f)
            boxes += CityBox(0f, 0.007f, sign * 34f, hs * 2f, 0.014f, 6.2f, ASPHALT_ROAD, roughness = 0.78f, metallic = 0.05f)
        }

        // Central CyberClub Plaza tile
        boxes += CityBox(0f, 0.025f, 0f, 13.6f, 0.050f, 13.6f, PLAZA_TILE, roughness = 0.72f, metallic = 0.08f)
        // Subtle plaza neon border frame
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(0f, 0.055f, sign * 6.85f, 13.8f, 0.015f, 0.18f, NEON_CYAN, unlit = true)
            boxes += CityBox(sign * 6.85f, 0.055f, 0f, 0.18f, 0.015f, 13.8f, NEON_VIOLET, unlit = true)
        }

        // Raised sidewalks under the 4 skyscraper blocks
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                val cx = sx * 26f
                val cz = sz * 24f
                boxes += CityBox(cx, 0.027f, cz, 14.4f, 0.054f, 14.6f, SIDEWALK, roughness = 0.80f, metallic = 0.05f)
                // Curb highlight edges facing inner avenues
                boxes += CityBox(cx - sx * 7.2f, 0.035f, cz, 0.25f, 0.070f, 14.8f, CURB_LIGHT, roughness = 0.65f)
                boxes += CityBox(cx, 0.035f, cz - sz * 7.3f, 14.6f, 0.070f, 0.25f, CURB_LIGHT, roughness = 0.65f)
                // Subtle glowing curb guide
                val curbColor = if (sx * sz > 0f) NEON_CYAN else NEON_PINK
                boxes += CityBox(cx - sx * 7.35f, 0.062f, cz, 0.10f, 0.016f, 14.2f, curbColor, unlit = true, detailOnly = true)
                boxes += CityBox(cx, 0.062f, cz - sz * 7.45f, 14.0f, 0.016f, 0.10f, curbColor, unlit = true, detailOnly = true)
            }
        }

        // Sidewalks framing perimeter edges
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(0f, 0.026f, sign * (hs - 2.2f), hs * 2f, 0.052f, 4.4f, SIDEWALK, roughness = 0.82f)
            boxes += CityBox(sign * (hs - 2.2f), 0.026f, 0f, 4.4f, 0.052f, hs * 2f, SIDEWALK, roughness = 0.82f)
        }

        // Sidewalks under East/West cargo cover strips
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(sign * 36f, 0.024f, 0f, 6.2f, 0.048f, 12.2f, SIDEWALK, roughness = 0.82f)
        }

        // Dashed amber center lane lines along main N-S and E-W avenues
        for (d in listOf(-40f, -34f, -28f, -22f, -12f, 12f, 22f, 28f, 34f, 40f)) {
            boxes += CityBox(0f, 0.024f, d, 0.24f, 0.016f, 2.8f, LINE_YELLOW, unlit = true)
            boxes += CityBox(d, 0.024f, 0f, 2.8f, 0.016f, 0.24f, LINE_YELLOW, unlit = true)
        }

        // White lane edge lines on main boulevards
        for (sign in listOf(-1f, 1f)) {
            boxes += CityBox(sign * 5.6f, 0.022f, 0f, 0.14f, 0.012f, hs * 1.88f, LINE_WHITE, unlit = true, detailOnly = true)
            boxes += CityBox(0f, 0.022f, sign * 5.6f, hs * 1.88f, 0.012f, 0.14f, LINE_WHITE, unlit = true, detailOnly = true)
        }

        // Crosswalk zebra stripes around the central plaza
        for (sign in listOf(-1f, 1f)) {
            for (k in -2..2) {
                val offset = k * 1.85f
                boxes += CityBox(offset, 0.028f, sign * 8.4f, 0.85f, 0.016f, 2.2f, LINE_WHITE, unlit = true)
                boxes += CityBox(sign * 8.4f, 0.028f, offset, 2.2f, 0.016f, 0.85f, LINE_WHITE, unlit = true)
            }
        }
    }

    private fun addCornerSkyscrapers(boxes: MutableList<CityBox>) {
        data class Tower(val cx: Float, val cz: Float, val hy: Float, val trim: Long, val alt: Long, val body: Long)
        val towers = listOf(
            Tower(-26f, -24f, 8.5f, NEON_PINK, NEON_CYAN, BLDG_DARK),
            Tower( 26f, -24f, 9.5f, NEON_CYAN, NEON_AMBER, BLDG_MID),
            Tower(-26f,  24f, 7.8f, NEON_VIOLET, NEON_PINK, BLDG_SLATE),
            Tower( 26f,  24f, 8.2f, NEON_CYAN, NEON_VIOLET, BLDG_DARK)
        )
        val hx = 5.2f
        val hz = 5.5f
        val w = hx * 2f
        val d = hz * 2f

        for (t in towers) {
            val h = t.hy * 2f
            // Main tower shell (exact AABB footprint)
            boxes += CityBox(t.cx, t.hy, t.cz, w, h, d, t.body, metallic = 0.22f, roughness = 0.48f)
            // Rooftop parapet & stepped mechanical penthouse
            boxes += CityBox(t.cx, h + 0.05f, t.cz, w + 0.14f, 0.26f, d + 0.14f, t.trim, unlit = true)
            boxes += CityBox(t.cx, h + 1.15f, t.cz, w * 0.60f, 2.1f, d * 0.60f, BLDG_TRIM_DARK, metallic = 0.30f, roughness = 0.45f)
            boxes += CityBox(t.cx, h + 2.22f, t.cz, w * 0.62f, 0.16f, d * 0.62f, t.alt, unlit = true)
            // Rooftop antenna mast + beacon
            boxes += CityBox(t.cx, h + 4.3f, t.cz, 0.28f, 4.2f, 0.28f, CURB_LIGHT, detailOnly = true)
            boxes += CityBox(t.cx, h + 6.5f, t.cz, 0.55f, 0.45f, 0.55f, t.trim, unlit = true)

            // Ground-floor illuminated storefront awning band
            boxes += CityBox(t.cx, 3.1f, t.cz, w + 0.35f, 0.28f, d + 0.35f, t.trim, unlit = true)
            boxes += CityBox(t.cx, 1.55f, t.cz, w + 0.08f, 2.4f, d + 0.08f, GLASS_DARK, metallic = 0.45f, roughness = 0.25f)

            // Lit horizontal window floors on all 4 sides (ultra low node count, crisp apartment look)
            val floorYList = listOf(4.8f, 6.9f, 9.0f, 11.1f, 13.2f, 15.3f).filter { it < h - 1.2f }
            floorYList.forEachIndexed { idx, fy ->
                val winCol = when ((idx + if (t.cx > 0f) 1 else 0) % 3) {
                    0 -> WIN_CYAN
                    1 -> WIN_WARM
                    else -> WIN_VIOLET
                }
                // Dark glass wrap backing
                boxes += CityBox(t.cx, fy, t.cz, w + 0.06f, 0.92f, d + 0.06f, GLASS_DARK, metallic = 0.4f, roughness = 0.25f, detailOnly = true)
                // Broken lit window strips facing X and Z so buildings don't look like uniform stripes
                val shift = if (idx % 2 == 0) 1.5f else -1.5f
                for (sz in listOf(-1f, 1f)) {
                    boxes += CityBox(t.cx + shift, fy, t.cz + sz * (hz + 0.07f), 5.6f, 0.66f, 0.08f, winCol, unlit = true)
                    boxes += CityBox(t.cx - shift * 2.1f, fy, t.cz + sz * (hz + 0.07f), 2.2f, 0.66f, 0.08f, if (idx % 2 == 0) WIN_WARM else WIN_CYAN, unlit = true, detailOnly = true)
                }
                for (sx in listOf(-1f, 1f)) {
                    boxes += CityBox(t.cx + sx * (hx + 0.07f), fy, t.cz - shift, 0.08f, 0.66f, 5.8f, winCol, unlit = true)
                    boxes += CityBox(t.cx + sx * (hx + 0.07f), fy, t.cz + shift * 2.1f, 0.08f, 0.66f, 2.3f, WIN_VIOLET, unlit = true, detailOnly = true)
                }
            }

            // Vertical glowing neon signboards facing the center arena
            val faceX = if (t.cx < 0f) 1f else -1f
            val faceZ = if (t.cz < 0f) 1f else -1f
            val signY = (h * 0.56f).coerceIn(6.5f, h - 3.5f)
            // Z-facing large horizontal billboard
            boxes += CityBox(t.cx, signY, t.cz + faceZ * (hz + 0.16f), 6.2f, 1.85f, 0.22f, BLDG_TRIM_DARK)
            boxes += CityBox(t.cx, signY, t.cz + faceZ * (hz + 0.30f), 5.7f, 1.35f, 0.08f, t.trim, unlit = true)
            boxes += CityBox(t.cx, signY, t.cz + faceZ * (hz + 0.35f), 4.0f, 0.35f, 0.06f, LINE_WHITE, unlit = true, detailOnly = true)
            // X-facing tall vertical neon blade sign
            boxes += CityBox(t.cx + faceX * (hx + 0.42f), signY + 0.8f, t.cz, 0.28f, 5.8f, 1.35f, BLDG_TRIM_DARK)
            boxes += CityBox(t.cx + faceX * (hx + 0.58f), signY + 0.8f, t.cz, 0.08f, 5.2f, 0.88f, t.alt, unlit = true)
        }
    }

    private fun addMidArenaDoorwayWalls(boxes: MutableList<CityBox>) {
        val walls = listOf(
            Triple(-10f, -10f, NEON_CYAN),
            Triple( 10f, -10f, NEON_PINK),
            Triple(-10f,  10f, NEON_VIOLET),
            Triple( 10f,  10f, NEON_CYAN)
        )
        for ((cx, cz, accent) in walls) {
            // Exact AABB footprint: hx=3.8, hy=2.5, hz=0.7 -> 7.6 x 5.0 x 1.4
            boxes += CityBox(cx, 2.5f, cz, 7.6f, 5.0f, 1.4f, WALL_CONCRETE, roughness = 0.70f, metallic = 0.14f)
            // Armored dark base skirt
            boxes += CityBox(cx, 0.55f, cz, 7.68f, 1.1f, 1.48f, BLDG_TRIM_DARK, metallic = 0.28f)
            // Corner steel columns
            for (sx in listOf(-3.55f, 3.55f)) {
                boxes += CityBox(cx + sx, 2.55f, cz, 0.55f, 5.15f, 1.56f, BLDG_SLATE, metallic = 0.25f)
            }
            // Horizontal lit neon shop sign panel on both faces
            for (sz in listOf(-0.74f, 0.74f)) {
                boxes += CityBox(cx, 3.45f, cz + sz, 5.6f, 0.95f, 0.08f, BLDG_TRIM_DARK)
                boxes += CityBox(cx, 3.45f, cz + sz * 1.06f, 5.1f, 0.52f, 0.06f, accent, unlit = true)
                boxes += CityBox(cx, 2.0f, cz + sz, 4.4f, 0.58f, 0.06f, WIN_CYAN, unlit = true, detailOnly = true)
            }
            // Top neon rail
            boxes += CityBox(cx, 5.02f, cz, 7.72f, 0.16f, 1.52f, accent, unlit = true)
        }
    }

    private fun addCentralMonument(boxes: MutableList<CityBox>) {
        // Exact AABB footprint: hx=2.2, hy=2.6, hz=2.2 -> 4.4 x 5.2 x 4.4
        boxes += CityBox(0f, 2.6f, 0f, 4.4f, 5.2f, 4.4f, BLDG_MID, metallic = 0.28f, roughness = 0.42f)
        boxes += CityBox(0f, 0.45f, 0f, 4.55f, 0.9f, 4.55f, BLDG_TRIM_DARK, metallic = 0.35f)
        // 4 glowing vertical corner edges
        for (sx in listOf(-2.22f, 2.22f)) {
            for (sz in listOf(-2.22f, 2.22f)) {
                boxes += CityBox(sx, 2.6f, sz, 0.24f, 5.2f, 0.24f, NEON_CYAN, unlit = true)
            }
        }
        // Horizontal wraparound LED screen bands
        boxes += CityBox(0f, 3.85f, 0f, 4.56f, 0.65f, 4.56f, NEON_PINK, unlit = true)
        boxes += CityBox(0f, 2.55f, 0f, 4.52f, 0.55f, 4.52f, NEON_VIOLET, unlit = true)
        boxes += CityBox(0f, 5.25f, 0f, 4.6f, 0.20f, 4.6f, NEON_CYAN, unlit = true)
        // Rooftop beacon pylon
        boxes += CityBox(0f, 6.2f, 0f, 1.6f, 1.7f, 1.6f, BLDG_TRIM_DARK, metallic = 0.3f)
        boxes += CityBox(0f, 7.15f, 0f, 1.75f, 0.22f, 1.75f, NEON_AMBER, unlit = true)
    }

    private fun addCyberCars(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Exact AABB footprints: (-16, 1.1, 0) & (16, 1.1, 0), hx=1.4, hy=1.1, hz=3.2 -> 2.8 x 2.2 x 6.4
        val cars = listOf(
            Triple(-16f, 0xFF283A5E, NEON_PINK),
            Triple( 16f, 0xFF332852, NEON_VIOLET)
        )
        for ((cx, bodyColor, trimColor) in cars) {
            // Lower armored chassis
            boxes += CityBox(cx, 0.72f, 0f, 2.75f, 0.96f, 6.2f, bodyColor, metallic = 0.42f, roughness = 0.34f)
            // Upper cabin / roof
            boxes += CityBox(cx, 1.58f, -0.25f, 2.38f, 0.88f, 3.6f, BLDG_TRIM_DARK, metallic = 0.38f, roughness = 0.32f)
            // Glowing wraparound windshield & side windows
            boxes += CityBox(cx, 1.56f, -0.25f, 2.44f, 0.48f, 3.1f, WIN_CYAN, unlit = true)
            // Roof tactical light bar
            boxes += CityBox(cx, 2.08f, -0.25f, 1.45f, 0.16f, 0.45f, trimColor, unlit = true)
            // Front hood bumpers & glowing headlights
            boxes += CityBox(cx, 0.48f, 3.16f, 2.65f, 0.36f, 0.22f, CRATE_METAL, metallic = 0.35f)
            boxes += CityBox(cx, 0.86f, 3.12f, 2.15f, 0.22f, 0.10f, WIN_WARM, unlit = true)
            // Rear bumper & glowing neon taillights
            boxes += CityBox(cx, 0.48f, -3.16f, 2.65f, 0.36f, 0.22f, CRATE_METAL, metallic = 0.35f)
            boxes += CityBox(cx, 0.86f, -3.12f, 2.25f, 0.22f, 0.10f, NEON_PINK, unlit = true)
            // Side neon under-skirt
            for (sx in listOf(-1.40f, 1.40f)) {
                boxes += CityBox(cx + sx, 0.34f, 0f, 0.08f, 0.12f, 4.4f, trimColor, unlit = true, detailOnly = true)
            }
            // 4 wheels seated on ground
            for (sx in listOf(-1.26f, 1.26f)) {
                for (sz in listOf(-1.85f, 1.85f)) {
                    cylinders += CityCylinder(cx + sx, 0.42f, sz, radius = 0.42f, height = 0.36f, color = TIRE_DARK, rotZDeg = 90f, roughness = 0.85f)
                }
            }
        }
    }

    private fun addBarricadeWalls(boxes: MutableList<CityBox>) {
        // Exact AABB footprints: (0, 0.95, -17) & (0, 0.95, 17), hx=3.6, hy=0.95, hz=1.0 -> 7.2 x 1.9 x 2.0
        val barriers = listOf(
            Pair(-17f, NEON_CYAN),
            Pair( 17f, NEON_PINK)
        )
        for ((cz, accent) in barriers) {
            // Reinforced jersey concrete wall
            boxes += CityBox(0f, 0.72f, cz, 7.2f, 1.44f, 1.92f, WALL_CONCRETE, roughness = 0.76f)
            // Stepped upper cap
            boxes += CityBox(0f, 1.62f, cz, 6.8f, 0.42f, 1.35f, CRATE_METAL, metallic = 0.28f)
            // Hazard yellow-black stripe bands
            for (sx in listOf(-2.4f, 0f, 2.4f)) {
                boxes += CityBox(sx, 0.75f, cz, 1.1f, 0.32f, 2.02f, LINE_YELLOW, unlit = true)
            }
            // Top neon edge strip
            boxes += CityBox(0f, 1.86f, cz, 6.85f, 0.12f, 1.40f, accent, unlit = true)
            // Side armored crate bolsters tucked neatly inside ends
            for (sx in listOf(-3.2f, 3.2f)) {
                boxes += CityBox(sx, 1.15f, cz, 1.15f, 1.15f, 1.78f, CRATE_WOOD, roughness = 0.80f, detailOnly = true)
            }
        }
    }

    private fun addCargoDepotsAndBarrels(boxes: MutableList<CityBox>, cylinders: MutableList<CityCylinder>) {
        // Exact AABB footprints: (-36, 1.4, 0) & (36, 1.4, 0), hx=2.5, hy=1.4, hz=5.2 -> 5.0 x 2.8 x 10.4
        val depots = listOf(
            Triple(-36f, 0xFF28425E, NEON_CYAN),
            Triple( 36f, 0xFF472C4A, NEON_PINK)
        )
        for ((cx, containerColor, accent) in depots) {
            // Main steel shipping container filling northern half of footprint
            boxes += CityBox(cx, 1.4f, -1.6f, 4.9f, 2.8f, 6.8f, containerColor, metallic = 0.32f, roughness = 0.52f)
            // Corrugated vertical container ribs
            for (rz in listOf(-4.2f, -2.5f, -0.8f, 0.9f)) {
                boxes += CityBox(cx, 1.4f, rz, 5.02f, 2.65f, 0.24f, BLDG_TRIM_DARK, metallic = 0.35f, detailOnly = true)
            }
            // Bright horizontal cargo stripe + roof neon trim
            boxes += CityBox(cx, 1.95f, -1.6f, 5.04f, 0.34f, 6.4f, LINE_YELLOW, unlit = true)
            boxes += CityBox(cx, 2.82f, -1.6f, 4.98f, 0.14f, 6.86f, accent, unlit = true)

            // Stacked tactical wooden/metal supply crates on southern side of exact same footprint (z: 2.0..5.0)
            boxes += CityBox(cx - 1.1f, 0.85f, 3.2f, 2.2f, 1.7f, 2.2f, CRATE_WOOD, roughness = 0.78f)
            boxes += CityBox(cx - 1.1f, 2.15f, 3.2f, 1.55f, 1.0f, 1.55f, CRATE_METAL, metallic = 0.3f)
            boxes += CityBox(cx - 1.1f, 0.85f, 3.2f, 2.28f, 0.16f, 2.28f, BLDG_TRIM_DARK, detailOnly = true)

            // Industrial hazard barrels grouped snugly next to crates inside exact footprint
            cylinders += CityCylinder(cx + 1.25f, 0.65f, 2.75f, radius = 0.48f, height = 1.30f, color = BARREL_RED)
            cylinders += CityCylinder(cx + 1.25f, 0.65f, 3.95f, radius = 0.48f, height = 1.30f, color = BARREL_AMBER)
            cylinders += CityCylinder(cx + 0.30f, 0.65f, 4.55f, radius = 0.46f, height = 1.30f, color = BARREL_TEAL)
            // Metallic top rim bands for readability
            cylinders += CityCylinder(cx + 1.25f, 1.31f, 2.75f, radius = 0.50f, height = 0.08f, color = LINE_YELLOW, unlit = true)
            cylinders += CityCylinder(cx + 1.25f, 1.31f, 3.95f, radius = 0.50f, height = 0.08f, color = LINE_WHITE, unlit = true)
        }
    }

    private fun addSkybridges(boxes: MutableList<CityBox>) {
        // Exact AABB footprints: (0, 8.8, -20) & (0, 8.8, 20), hx=18, hy=0.55, hz=1.8 -> 36 x 1.1 x 3.6
        val bridges = listOf(
            Pair(-20f, NEON_VIOLET),
            Pair( 20f, NEON_CYAN)
        )
        for ((cz, accent) in bridges) {
            boxes += CityBox(0f, 8.8f, cz, 36f, 1.1f, 3.6f, BLDG_DARK, metallic = 0.30f, roughness = 0.45f)
            // Glowing underside light track
            boxes += CityBox(0f, 8.20f, cz, 35.6f, 0.14f, 3.70f, accent, unlit = true)
            // Side illuminated glass rail strips
            for (sz in listOf(-1.84f, 1.84f)) {
                boxes += CityBox(0f, 9.55f, cz + sz, 35.4f, 0.52f, 0.10f, WIN_CYAN, unlit = true, detailOnly = true)
                boxes += CityBox(0f, 9.90f, cz + sz, 35.6f, 0.14f, 0.16f, accent, unlit = true)
            }
        }
    }

    private fun addPerimeterMegacityWalls(boxes: MutableList<CityBox>, hs: Float) {
        val t = 1.4f
        val full = hs + t * 2f
        val w = full * 2f
        val d = t * 2f
        val h = 8.5f
        val hy = h * 0.5f

        for (sign in listOf(-1f, 1f)) {
            val zPos = sign * (hs + t)
            val xPos = sign * (hs + t)
            // North & South main walls (exact AABB footprints)
            boxes += CityBox(0f, hy, zPos, w, h, d, BLDG_DARK, metallic = 0.2f, roughness = 0.55f)
            boxes += CityBox(0f, h - 0.14f, zPos, w, 0.28f, d + 0.16f, NEON_CYAN, unlit = true)
            boxes += CityBox(0f, 4.2f, zPos - sign * (t + 0.08f), w * 0.85f, 0.35f, 0.12f, if (sign < 0f) NEON_PINK else NEON_VIOLET, unlit = true)

            // West & East main walls (exact AABB footprints)
            boxes += CityBox(xPos, hy, 0f, d, h, w, BLDG_MID, metallic = 0.2f, roughness = 0.55f)
            boxes += CityBox(xPos, h - 0.14f, 0f, d + 0.16f, 0.28f, w, if (sign < 0f) NEON_VIOLET else NEON_PINK, unlit = true)
            boxes += CityBox(xPos - sign * (t + 0.08f), 4.2f, 0f, 0.12f, 0.35f, w * 0.85f, NEON_CYAN, unlit = true)

            // Architectural pilasters & lit window panels along inner wall faces
            for (p in listOf(-32f, -16f, 0f, 16f, 32f)) {
                boxes += CityBox(p, hy, zPos - sign * (t + 0.20f), 1.4f, h, 0.45f, BLDG_SLATE, detailOnly = true)
                boxes += CityBox(xPos - sign * (t + 0.20f), hy, p, 0.45f, h, 1.4f, BLDG_SLATE, detailOnly = true)
                if (p != 0f) {
                    val wc = if (p > 0f) WIN_CYAN else WIN_WARM
                    boxes += CityBox(p + 6f, 6.2f, zPos - sign * (t + 0.10f), 4.8f, 1.15f, 0.08f, wc, unlit = true, detailOnly = true)
                    boxes += CityBox(xPos - sign * (t + 0.10f), 6.2f, p - 6f, 0.08f, 1.15f, 4.8f, WIN_VIOLET, unlit = true, detailOnly = true)
                }
            }
        }
    }

    private fun addDistantSkyline(boxes: MutableList<CityBox>, hs: Float) {
        val dist = hs + 18f
        val specs = listOf(
            // (x, z, width, height, depth, accentColor)
            Triple(Vec3(-46f, 19f, -dist), Vec3(14f, 38f, 12f), NEON_PINK),
            Triple(Vec3(-20f, 25f, -dist - 6f), Vec3(15f, 50f, 14f), NEON_CYAN),
            Triple(Vec3( 10f, 22f, -dist - 2f), Vec3(16f, 44f, 13f), NEON_VIOLET),
            Triple(Vec3( 38f, 28f, -dist - 4f), Vec3(14f, 56f, 12f), NEON_AMBER),

            Triple(Vec3(-42f, 24f,  dist + 4f), Vec3(15f, 48f, 12f), NEON_CYAN),
            Triple(Vec3(-12f, 20f,  dist + 2f), Vec3(14f, 40f, 13f), NEON_PINK),
            Triple(Vec3( 18f, 27f,  dist + 6f), Vec3(16f, 54f, 14f), NEON_CYAN),
            Triple(Vec3( 46f, 18f,  dist + 2f), Vec3(13f, 36f, 12f), NEON_VIOLET),

            Triple(Vec3(-dist - 4f, 23f, -34f), Vec3(12f, 46f, 15f), NEON_VIOLET),
            Triple(Vec3(-dist - 2f, 29f,  -4f), Vec3(14f, 58f, 16f), NEON_CYAN),
            Triple(Vec3(-dist - 4f, 21f,  30f), Vec3(12f, 42f, 14f), NEON_PINK),

            Triple(Vec3( dist + 4f, 26f, -30f), Vec3(13f, 52f, 15f), NEON_CYAN),
            Triple(Vec3( dist + 2f, 22f,   6f), Vec3(12f, 44f, 15f), NEON_PINK),
            Triple(Vec3( dist + 4f, 27f,  36f), Vec3(14f, 54f, 14f), NEON_AMBER)
        )
        specs.forEachIndexed { idx, (pos, sz, accent) ->
            boxes += CityBox(pos.x, pos.y, pos.z, sz.x, sz.y, sz.z, if (idx % 2 == 0) BLDG_DARK else BLDG_MID, roughness = 0.65f)
            // Rooftop glowing crown
            boxes += CityBox(pos.x, sz.y + 0.35f, pos.z, sz.x + 0.4f, 0.7f, sz.z + 0.4f, accent, unlit = true)
            // High glowing window bands
            val wc = when (idx % 3) {
                0 -> WIN_CYAN
                1 -> WIN_WARM
                else -> WIN_VIOLET
            }
            boxes += CityBox(pos.x, sz.y * 0.68f, pos.z, sz.x + 0.25f, 1.8f, sz.z + 0.25f, wc, unlit = true)
            boxes += CityBox(pos.x, sz.y * 0.46f, pos.z, sz.x + 0.25f, 1.4f, sz.z + 0.25f, accent, unlit = true, detailOnly = true)
        }
    }

    private fun addNightSkyAndMoon(boxes: MutableList<CityBox>, spheres: MutableList<CitySphere>) {
        // Lightweight unlit twilight-night sky dome shell inside camera far clip (220m)
        val r = 104f
        val span = r * 2.15f
        for (sign in listOf(-1f, 1f)) {
            // Horizon purple glow band
            boxes += CityBox(0f, 16f, sign * r, span, 36f, 1.0f, SKY_HORIZON, unlit = true)
            boxes += CityBox(sign * r, 16f, 0f, 1.0f, 36f, span, SKY_HORIZON, unlit = true)
            // Mid indigo sky wall
            boxes += CityBox(0f, 52f, sign * r, span, 40f, 1.0f, SKY_MID, unlit = true)
            boxes += CityBox(sign * r, 52f, 0f, 1.0f, 40f, span, SKY_MID, unlit = true)
        }
        // Zenith deep indigo cap
        boxes += CityBox(0f, 74f, 0f, span, 1.0f, span, SKY_TOP, unlit = true)

        // Bright cyber moon in the North-West sky
        spheres += CitySphere(-44f, 56f, -94f, radius = 9.5f, color = 0xFFE2E8F0)
        // Subtle distant stars on upper sky walls
        val stars = listOf(
            Vec3(-65f, 62f, -101f), Vec3(-18f, 66f, -101f), Vec3(24f, 60f, -101f), Vec3(62f, 64f, -101f),
            Vec3(-48f, 64f,  101f), Vec3( 12f, 62f,  101f), Vec3(58f, 58f,  101f),
            Vec3(-101f, 61f, -35f), Vec3(-101f, 65f,  28f), Vec3(101f, 62f, -26f), Vec3(101f, 66f, 36f)
        )
        for (st in stars) {
            boxes += CityBox(st.x, st.y, st.z, 0.75f, 0.75f, 0.75f, LINE_WHITE, unlit = true, detailOnly = true)
        }
    }
}
